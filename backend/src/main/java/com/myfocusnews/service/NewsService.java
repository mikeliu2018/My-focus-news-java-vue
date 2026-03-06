package com.myfocusnews.service;

import com.myfocusnews.model.News;
import com.myfocusnews.repository.NewsRepository;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import jakarta.persistence.criteria.Predicate;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;

import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.stream.Stream;

@Service
@EnableScheduling
public class NewsService {

    private static final Logger logger = LoggerFactory.getLogger(NewsService.class);

    @Autowired
    private NewsRepository newsRepository;

    @Autowired
    private SseService sseService;
    
    // Track active tasks to determine when a refresh cycle is complete
    private final java.util.concurrent.atomic.AtomicInteger activeTasks = new java.util.concurrent.atomic.AtomicInteger(0);
    // Track number of new items in the current batch
    private final java.util.concurrent.atomic.AtomicInteger currentBatchNewCount = new java.util.concurrent.atomic.AtomicInteger(0);

    // Create a thread pool for parallel execution
    // Size 3 (Concurrent) to speed up processing while still being mindful of rate limits
    // Using newFixedThreadPool instead of newSingleThreadExecutor so we can cast to ThreadPoolExecutor for monitoring
    private final ExecutorService executorService = Executors.newFixedThreadPool(3);

    @PreDestroy
    public void shutdown() {
        executorService.shutdown();
    }

    public List<News> getAllNews() {
        return newsRepository.findAllByOrderByGmdateDesc();
    }

    public List<News> getNewsByCategory(String category) {
        // Reuse pageable method or keep for legacy, here keeping legacy logic via pageable
        Pageable pageable = PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "gmdate"));
        return newsRepository.findAll((root, query, cb) -> 
            cb.equal(root.get("category"), category), 
            pageable
        ).getContent();
    }

    public Page<News> searchNews(String keyword, String category, String startDate, String endDate, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "gmdate"));
        
        String startStr = null;
        String endStr = null;
        if (startDate != null && !startDate.isEmpty() && endDate != null && !endDate.isEmpty()) {
            startStr = startDate.contains("T") ? startDate : startDate + "T00:00:00Z";
            endStr = endDate.contains("T") ? endDate : endDate + "T23:59:59Z";
        }

        logger.info("Search Params - Category: {}, Keyword: {}, Start: {}, End: {}, Page: {}, Size: {}", category, keyword, startDate, endDate, page, size);

        boolean useFts = false;
        String[] tokens = null;

        if (keyword != null && !keyword.trim().isEmpty()) {
            tokens = keyword.trim().split("\\s+");
            useFts = true;
            for (String token : tokens) {
                // FTS5 trigram tokenizer requires at least 3 characters for reliable matching.
                // If any token is shorter than 3 chars, fallback to standard LIKE search.
                if (token.length() < 3) {
                    useFts = false;
                    break;
                }
            }
        }

        // Use FTS5 Native Query only if all tokens are compatible
        if (useFts) {
            StringBuilder ftsBuilder = new StringBuilder();
            for (String token : tokens) {
                if (ftsBuilder.length() > 0) ftsBuilder.append(" AND ");
                // Escape quotes and wrap in quotes for phrase matching
                ftsBuilder.append("\"").append(token.replace("\"", "\"\"")).append("\"");
            }
            return newsRepository.searchByFts(ftsBuilder.toString(), category, startStr, endStr, pageable);
        }

        // Fallback to JPA Specification (LIKE) for short keywords or no keywords
        final String finalStart = startStr;
        final String finalEnd = endStr;
        final String[] finalTokens = tokens;
        
        return newsRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Filter by Keywords (LIKE fallback)
            if (finalTokens != null && finalTokens.length > 0) {
                for (String token : finalTokens) {
                    String likePattern = "%" + token + "%";
                    Predicate titleLike = cb.like(root.get("title"), likePattern);
                    Predicate contentLike = cb.like(root.get("content"), likePattern);
                    predicates.add(cb.or(titleLike, contentLike));
                }
            }

            // Filter by Category
            if (category != null && !category.isEmpty()) {
                predicates.add(cb.equal(root.get("category"), category));
            }

            // Filter by Date Range
            if (finalStart != null && finalEnd != null) {
                predicates.add(cb.between(root.get("gmdate"), finalStart, finalEnd));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        }, pageable);
    }

    public List<News> convertRssFeeds() {
        // ... (rename or reuse fetchRssFeeds)
        return null;
    }

    @Scheduled(fixedRate = 300000) // Run every 5 minutes
    public void fetchRssFeeds() {
        if (executorService instanceof ThreadPoolExecutor) {
            ThreadPoolExecutor tpe = (ThreadPoolExecutor) executorService;
            if (tpe.getQueue().size() > 0 || tpe.getActiveCount() > 0) {
                logger.info("Previous fetch cycle still in progress (Queue: {}, Active: {}). Skipping this scheduled run.", 
                    tpe.getQueue().size(), tpe.getActiveCount());
                return;
            }
        }

        logger.info("Starting RSS feed fetch (Task Worker Mode)...");
        
        // Notify clients that refresh has started
        sseService.sendRefreshStart();
        
        // Reset counters
        currentBatchNewCount.set(0);

        // Sources from My-focus-news
        String[][] feeds = {
            {"https://feeds.feedburner.com/rsscna/politics", "政治"},
            {"https://feeds.feedburner.com/rsscna/intworld", "國際"},
            {"https://feeds.feedburner.com/rsscna/mainland", "兩岸"},
            {"https://feeds.feedburner.com/rsscna/finance", "產經證券"},
            {"https://feeds.feedburner.com/rsscna/technology", "科技"},
            {"https://feeds.feedburner.com/rsscna/lifehealth", "生活"},
            {"https://feeds.feedburner.com/rsscna/social", "社會"},
            {"https://feeds.feedburner.com/rsscna/local", "地方"},
            {"https://feeds.feedburner.com/rsscna/culture", "文化"},
            {"https://feeds.feedburner.com/rsscna/sport", "運動"},
            {"https://feeds.feedburner.com/rsscna/stars", "娛樂"}
        };
        
        // Reset or set initial task count
        // Note: ThreadPool executor might execute tasks very fast.
        // We set initial count to number of feeds
        activeTasks.set(feeds.length);

        // Submit feed fetch tasks to the single worker thread
        // The worker will sequentially fetch feeds, find new items, and then sequentialy enrich them.
        for (String[] feed : feeds) {
            executorService.submit(() -> processFeedTask(feed[0], feed[1]));
        }
    }

    // Check if all tasks are done and notify
    private void checkCompletion() {
        if (activeTasks.decrementAndGet() == 0) {
            logger.info("All refresh tasks completed.");
            sseService.sendRefreshCompleted(currentBatchNewCount.get());
        }
    }

    // Task 1: Fetch Feed & Submit Enrichment Tasks
    private void processFeedTask(String url, String category) {
        try {
            List<News> newItems = fetchNewItems(url, category);
            
            if (!newItems.isEmpty()) {
                String msg = String.format("[%s] 已發現 %d 則新內容，開始處理...", category, newItems.size());
                sseService.sendFeedStatus(msg);
                
                logger.info("Feed {} has {} new items. Queueing enrichment...", category, newItems.size());
                // Increment active tasks count BEFORE submitting to ensure count doesn't drop to 0 prematurely
                activeTasks.addAndGet(newItems.size());
                
                for (News news : newItems) {
                    executorService.submit(() -> processEnrichmentTask(news));
                }
            }
        } catch (Exception e) {
            logger.error("Error processing feed task {}: {}", url, e.getMessage());
        } finally {
            checkCompletion();
        }
    }

    // Task 2: Enrich & Save
    private void processEnrichmentTask(News news) {
        try {
            enrichNewsData(news);
            newsRepository.save(news);
            
            currentBatchNewCount.incrementAndGet();
            
            // Notify new item saved
            sseService.sendNewNewsCount(); 
            logger.info("Saved news: {}", news.getTitle());
        } catch (Exception e) {
            logger.error("Error processing enrichment task for {}: {}", news.getTitle(), e.getMessage());
        } finally {
            checkCompletion();
        }
    }

    private List<News> fetchNewItems(String urlString, String category) {
        List<News> newItems = new ArrayList<>();
        try {
            // Polite delay between feed fetches
            Thread.sleep(3000);

            URL url = new URL(urlString);
            java.net.HttpURLConnection httpcon = (java.net.HttpURLConnection) url.openConnection();
            // Mimic a real browser to avoid 403/429
            httpcon.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36");
            httpcon.setConnectTimeout(10000);
            httpcon.setReadTimeout(10000);
            
            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(new XmlReader(httpcon));

            List<String> linksToCheck = new ArrayList<>();
            for (SyndEntry entry : feed.getEntries()) {
                linksToCheck.add(UUID.nameUUIDFromBytes(entry.getLink().getBytes()).toString());
            }
            List<String> existingIds = newsRepository.findAllById(linksToCheck).stream().map(News::getId).toList();

            for (SyndEntry entry : feed.getEntries()) {
                String link = entry.getLink();
                String id = UUID.nameUUIDFromBytes(link.getBytes()).toString();

                if (!existingIds.contains(id)) {
                    News news = new News();
                    news.setId(id);
                    news.setTitle(entry.getTitle());
                    news.setLink(link);
                    news.setCategory(category);

                    Date date = entry.getPublishedDate() != null ? entry.getPublishedDate() : new Date();
                    news.setGmdate(date.toInstant().toString());

                    if (entry.getDescription() != null) {
                        news.setContent(entry.getDescription().getValue());
                    }

                    // Basic image from RSS enclosure
                    if (!entry.getEnclosures().isEmpty()) {
                        news.setImage(entry.getEnclosures().get(0).getUrl());
                    }

                    newItems.add(news);
                }
            }
        } catch (Exception e) {
            logger.error("Error fetching/parsing RSS from {}: {}", urlString, e.getMessage());
        }
        return newItems;
    }

    // Original fetchAndSave is replaced by fetchNewItems + enrichment logic in fetchRssFeeds
    // Keeping this commented or removed.
    // private int fetchAndSave(String urlString, String category) { ... }

    private void enrichNewsData(News news) {
        if (news.getLink() == null || news.getLink().isEmpty()) {
            return;
        }
        try {
            // Enhanced "Turtle Mode" delay (3-6 seconds) to strictly avoid 429
            Thread.sleep((long) (3000 + Math.random() * 3000));

            Document doc = Jsoup.connect(news.getLink())
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "zh-TW,zh;q=0.9,en-US;q=0.8,en;q=0.7")
                .timeout(15000)
                .get();

            // 1. 抓取 Open Graph Image
            if (news.getImage() == null || news.getImage().isEmpty()) {
                Element ogImage = doc.selectFirst("meta[property=og:image]");
                if (ogImage != null) {
                    news.setImage(ogImage.attr("content"));
                }
            }

            // 2. 抓取文章內文
            // 由於 RSS 通常只給摘要，這裡嘗試抓取更多內容。
            // 嘗試多種常見的內文選取器
            Element articleContent = doc.selectFirst("div.paragraph"); // CNA 常見結構
            if (articleContent == null) articleContent = doc.selectFirst("article");
            if (articleContent == null) articleContent = doc.selectFirst("div[itemprop='articleBody']");
            if (articleContent == null) articleContent = doc.selectFirst("div.entry-content");
            
            if (articleContent != null) {
                // 使用 Safelist 來保留 HTML 格式 (如 <p>, <br>, <ul> 等)，但過濾掉危險或不需要的標籤
                // 這能大幅提升閱讀性，因為保留了段落與結構
                String cleanedHtml = Jsoup.clean(articleContent.html(), Safelist.relaxed());
                
                // 如果抓到的內容比原本的 RSS 摘要豐富，就替換或補充
                if (cleanedHtml.length() > (news.getContent() != null ? news.getContent().length() : 0)) {
                    news.setContent(cleanedHtml);
                }
            } else {
                // Fallback: 嘗試 og:description
                Element ogDesc = doc.selectFirst("meta[property=og:description]");
                if (ogDesc != null) {
                    String desc = ogDesc.attr("content");
                     if (desc.length() > (news.getContent() != null ? news.getContent().length() : 0)) {
                        // 將純文字包裹在 <p> 中，以保持一致的顯示效果
                        news.setContent("<p>" + desc + "</p>");
                    }
                }
            }

        } catch (Exception e) {
            logger.warn("Failed to scrape extra data from {}: {}", news.getLink(), e.getMessage());
        }
    }

    public long countNewsSince(String since) {
        return newsRepository.countByGmdateGreaterThan(since);
    }

    public News getNewsById(String id) {
        return newsRepository.findById(id).orElse(null);
    }
}
