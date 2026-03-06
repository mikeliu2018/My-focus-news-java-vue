package com.myfocusnews.controller;

import com.myfocusnews.model.News;
import com.myfocusnews.service.NewsService;
import com.myfocusnews.service.SseService;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/news")
@CrossOrigin(origins = "*") // Allow all origins for development
public class NewsController {

    @Autowired
    private NewsService newsService;

    @Autowired
    private SseService sseService;

    @GetMapping("/stream")
    public SseEmitter streamNews() {
        return sseService.subscribe();
    }

    @GetMapping
    public ResponseEntity<Page<News>> getNews(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
         return ResponseEntity.ok(newsService.searchNews(keyword, category, startDate, endDate, page, size));
    }

    @PostMapping("/fetch") // Manually trigger fetch
    public ResponseEntity<String> triggerFetch() {
        newsService.fetchRssFeeds();
        return ResponseEntity.ok("RSS Fetch triggered successfully.");
    }

    @GetMapping("/updates/count")
    public ResponseEntity<Long> getNewNewsCount(@RequestParam String since) {
        return ResponseEntity.ok(newsService.countNewsSince(since));
    }
}
