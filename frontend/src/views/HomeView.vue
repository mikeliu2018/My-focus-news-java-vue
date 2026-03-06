<template>
  <div class="home-container">
    <a-typography-title :level="2" class="page-title">我的關注新聞</a-typography-title>

    <a-card title="過濾條件" class="filter-card">
      <a-form :model="formState">
        <a-row :gutter="[16, 16]">
          <a-col :xs="24" :sm="12" :md="8">
            <a-form-item label="類別" name="category" style="margin-bottom: 0;">
              <a-select v-model:value="formState.category" placeholder="請選擇一種類別" style="width: 100%">
                <a-select-option v-for="cat in categories" :key="cat.key" :value="cat.key">{{ cat.value }}</a-select-option>
              </a-select>
            </a-form-item>
          </a-col>
          <a-col :xs="24" :sm="12" :md="8">
            <a-form-item label="關鍵字" name="keyword" style="margin-bottom: 0;">
              <a-input
                v-model:value="formState.keyword"
                placeholder="搜尋標題..."
                allowClear
                @compositionstart="onCompositionStart"
                @compositionend="onCompositionEnd"
              />
            </a-form-item>
          </a-col>
          <a-col :xs="24" :sm="24" :md="8">
            <a-form-item label="發佈時間" name="dateRange" style="margin-bottom: 0;">
              <a-range-picker v-model:value="formState.dateRange" value-format="YYYY-MM-DD" allowClear style="width: 100%" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-card>

    <a-card title="查詢結果" class="result-card" :bodyStyle="{ padding: '16px' }">
      <template #extra>
        <a-space size="middle" wrap class="result-actions">
          <a-button type="primary" @click="fetchNewFeeds" :loading="fetching">刷新來源</a-button>
          <div class="desktop-only" style="display: inline-block;">
            <a-radio-group v-model:value="viewMode" button-style="solid" @change="onViewModeChange">
              <a-radio-button value="pagination">分頁模式</a-radio-button>
              <a-radio-button value="infinite">滾動模式</a-radio-button>
            </a-radio-group>
          </div>
        </a-space>
      </template>

      <transition name="fade" mode="out-in">
        <div v-if="loading && !loadingMore" key="skeleton" class="skeleton-container">
           <div v-for="i in 5" :key="i" style="margin-bottom: 20px;">
              <a-skeleton active avatar :paragraph="{ rows: 1 }" />
           </div>
        </div>
        <div v-else key="content">
            <!-- 分頁模式 -->
            <div v-if="viewMode === 'pagination'">
                <div class="desktop-only">
                    <a-table
                      :columns="columns"
                      :data-source="newsList"
                      :loading="false"
                      row-key="id"
                      :pagination="pagination"
                      @change="handleTableChange"
                      :scroll="{ x: 'max-content' }"
                    >
                      <template #bodyCell="{ column, record }">
                        <template v-if="column.key === 'image'">
                           <img v-if="record.image" :src="record.image" style="max-height: 80px; max-width: 120px; object-fit: cover;" />
                           <span v-else>-</span>
                        </template>
                        <template v-else-if="column.key === 'title'">
                           <a :href="record.link" target="_blank">{{ record.title }}</a>
                        </template>
                         <template v-else-if="column.key === 'action'">
                          <a-space>
                              <a-button type="primary" size="small" @click="showDetail(record)">詳細</a-button>
                              <a-button
                                  v-if="isLoggedIn"
                                  type="text"
                                  size="small"
                                  @click="toggleFollow(record)"
                                  :style="{ color: followedNewsIds.includes(record.id) ? 'red' : 'gray' }"
                              >
                                  <template #icon>
                                      <HeartFilled v-if="followedNewsIds.includes(record.id)" />
                                      <HeartOutlined v-else />
                                  </template>
                              </a-button>
                          </a-space>
                        </template>
                      </template>
                    </a-table>
                </div>
            </div>

            <!-- 滾動模式 -->
            <div v-if="viewMode === 'infinite'">
                <div class="card-list-container">
                   <a-row :gutter="[16, 16]">
                       <a-col :xs="24" :sm="24" :md="12" :lg="8" :xl="8" v-for="item in newsList" :key="item.id">
                           <!-- Standard AntD Card Layout based on User Request -->
                           <a-card hoverable class="beautiful-card">
                               <template #title>
                                   <span class="beautiful-card-header-title">{{ item.category }}</span>
                               </template>
                               
                               <template #cover v-if="item.image">
                                   <img :src="item.image" alt="news image" class="beautiful-cover-image" />
                               </template>
                               
                               <a-card-meta>
                                    <template #title>
                                        <a :href="item.link" target="_blank" class="beautiful-card-title">{{ item.title }}</a>
                                    </template>
                                    <template #description>
                                        <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 12px;">
                                            <span class="beautiful-card-desc">
                                                {{ item.gmdate }}
                                            </span>
                                            <a-button type="primary" size="small" @click="showDetail(item)" style="border-radius: 4px; box-shadow: 0 2px 4px rgba(24, 144, 255, 0.3);">詳細</a-button>
                                        </div>
                                    </template>
                                </a-card-meta>

                               <template #actions>
                                   <span key="heart" @click="toggleFollow(item)">
                                        <a-tooltip :title="!isLoggedIn ? '請先登入以收藏新聞' : ''">
                                            <HeartFilled v-if="isLoggedIn && followedNewsIds.includes(item.id)" :style="{ color: '#ff6b6b' }" />
                                            <HeartOutlined v-else :style="{ color: isLoggedIn ? '#ff6b6b' : '#ccc' }" />
                                        </a-tooltip>
                                   </span>
                                   <span key="share" @click="shareNews(item)">
                                       <ShareAltOutlined :style="{ color: '#4ecdc4' }" />
                                   </span>
                                   <span key="comment" @click="showDetail(item)">
                                       <EditOutlined :style="{ color: '#45b7d1' }" />
                                   </span>
                               </template>
                           </a-card>
                       </a-col>
                   </a-row>
                </div>
                <div v-if="loadingMore" style="text-align: center; margin: 16px 0;">
                  <a-spin />
                </div>
                <div v-if="newsList.length > 0 && newsList.length >= pagination.total" style="text-align: center; margin: 16px 0; color: #999;">
                  已經到底了喵🐈💨
                </div>
            </div>
        </div>
      </transition>
    </a-card>

    <a-modal
        v-model:open="modalVisible"
        :title="selectedNews?.title"
        width="900px"
        centered
        :footer="null"
    >
        <div v-if="selectedNews">
            <p style="color: grey">{{ selectedNews.gmdate }} | {{ selectedNews.category }}</p>
            <img v-if="selectedNews.image" :src="selectedNews.image" style="width: 100%; margin-bottom: 20px; border-radius: 8px;" />
            <div class="news-content" v-html="sanitize(selectedNews.content)"></div>
            <div style="margin-top: 20px; text-align: right;">
                <a :href="selectedNews.link" target="_blank">前往來源閱讀全文 &rarr;</a>
            </div>

            <a-divider />

            <h3>評論區</h3>
            <div v-if="comments.length > 0">
                <a-list item-layout="horizontal" :data-source="comments">
                    <template #renderItem="{ item }">
                        <a-list-item>
                            <a-list-item-meta :description="item.createdAt">
                                <template #title>
                                    {{ item.username }}
                                </template>
                            </a-list-item-meta>
                            {{ item.content }}
                        </a-list-item>
                    </template>
                </a-list>
            </div>
            <div v-else>
                <p>目前沒有評論。</p>
            </div>

            <div v-if="isLoggedIn" style="margin-top: 20px;">
                <a-textarea v-model:value="newComment" placeholder="輸入您的評論..." :rows="4" />
                <a-button type="primary" style="margin-top: 10px;" :loading="sendingComment" @click="submitComment">發表評論</a-button>
            </div>
            <div v-else style="margin-top: 20px;">
                <p>請 <router-link to="/login">登入</router-link> 以發表評論。</p>
            </div>
        </div>
    </a-modal>

    <a-back-top />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted, computed, watch } from 'vue';
import axios from 'axios';
import { useAuthStore } from '../stores/auth.store';
import { useNewsStore } from '../stores/news.store';
import { HeartOutlined, HeartFilled, ShareAltOutlined, EditOutlined } from '@ant-design/icons-vue';
import { message } from 'ant-design-vue';

// 既然你懶得裝套件，那就手寫一個防抖函數給你吧！(哼)
const debounce = (fn, delay) => {
  let timeoutId;
  return (...args) => {
    if (timeoutId) clearTimeout(timeoutId);
    timeoutId = setTimeout(() => {
      fn(...args);
    }, delay);
  };
};

const authStore = useAuthStore();
const newsStore = useNewsStore(); 
const isLoggedIn = computed(() => authStore.status.loggedIn);

const categories = [
    { key: '', value: '全部' },
    { key: '政治', value: '政治' },
    { key: '國際', value: '國際' },
    { key: '兩岸', value: '兩岸' },
    { key: '產經證券', value: '產經證券' },
    { key: '科技', value: '科技' },
    { key: '生活', value: '生活' },
    { key: '社會', value: '社會' },
    { key: '地方', value: '地方' },
    { key: '文化', value: '文化' },
    { key: '運動', value: '運動' },
    { key: '娛樂', value: '娛樂' },
];

const columns = [
  { title: '類別', dataIndex: 'category', key: 'category', width: 100 },
  { title: '參考照片', key: 'image', width: 150 },
  { title: '標題', dataIndex: 'title', key: 'title' },
  { title: '發佈時間', dataIndex: 'gmdate', key: 'gmdate', width: 200 },
  { title: '操作', key: 'action', width: 150 },
];

const formState = reactive({
    category: '',
    keyword: '',
    dateRange: []
});

const newsList = ref([]);
const loading = ref(false);
const loadingMore = ref(false);
const viewMode = ref('pagination'); // pagination | infinite
// Bind fetching state to shared Store
const fetching = computed(() => newsStore.isFetching);
const modalVisible = ref(false);
const selectedNews = ref(null);
const followedNewsIds = ref([]);
const comments = ref([]);
const newComment = ref('');
const sendingComment = ref(false);
const lastSearchedParams = ref({
    category: '',
    keyword: '',
    dateRange: []
});

const pagination = reactive({
    current: 1,
    pageSize: 10,
    total: 0,
    showSizeChanger: true,
    pageSizeOptions: ['10', '20', '60']
});

let cancelTokenSource = null;

const onViewModeChange = () => {
    // 切換模式時重置分頁
    pagination.current = 1;
    loadNews();
};

const handleScroll = () => {
    if (viewMode.value !== 'infinite') return;
    if (loading.value || loadingMore.value) return;

    if (newsList.value.length >= pagination.total) {
        return;
    }

    const scrollY = window.scrollY;
    const windowHeight = window.innerHeight;
    const documentHeight = document.documentElement.scrollHeight;

    if (scrollY + windowHeight >= documentHeight - 100) {
        pagination.current += 1;
        loadNews(true);
    }
};

const loadNews = async (isAppend = false) => {
    if (!isAppend && cancelTokenSource) {
        cancelTokenSource.cancel('Operation canceled by the user.');
    }
    
    if (!isAppend) {
        cancelTokenSource = axios.CancelToken.source();
        loading.value = true;
        newsList.value = [];
    } else {
        loadingMore.value = true;
    }

    try {
        const params = {
            page: pagination.current - 1,
            size: pagination.pageSize
        };

        // 若為滾動模式，固定抓多一點
        if (viewMode.value === 'infinite' && isAppend) {
            params.size = 12;
        }

        if (formState.category) params.category = formState.category;
        if (formState.keyword) params.keyword = formState.keyword;
        if (formState.dateRange && formState.dateRange.length === 2) {
            params.startDate = formState.dateRange[0];
            params.endDate = formState.dateRange[1];
        }

        const delayPromise = new Promise(resolve => setTimeout(resolve, !isAppend ? 800 : 0));
        const [response] = await Promise.all([
            axios.get('/api/news', {
                params,
                cancelToken: !isAppend ? cancelTokenSource.token : undefined
            }),
            delayPromise
        ]);

        let items = [];
        let total = 0;

        if (response.data && response.data.content) {
             items = response.data.content;
             total = response.data.totalElements;
        } else if (Array.isArray(response.data)) {
             items = response.data;
             total = items.length;
        }

        const parsedItems = items.map(item => ({
            ...item,
            gmdate: item.gmdate ? new Date(item.gmdate).toLocaleString() : ''
        }));

        if (isAppend) {
            newsList.value.push(...parsedItems);
        } else {
            newsList.value = parsedItems;
        }

        pagination.total = total;
        
        lastSearchedParams.value = {
            category: formState.category,
            keyword: (formState.keyword || '').trim(),
            dateRange: formState.dateRange ? [...formState.dateRange] : []
        };

        if (!isAppend) {
            loading.value = false;
        } else {
            loadingMore.value = false;
        }
    } catch (e) {
        if (axios.isCancel(e)) {
            console.log('Request canceled', e.message);
        } else {
            console.error(e);
            if (!isAppend) loading.value = false;
            else loadingMore.value = false;
        }
    }
};

const handleTableChange = (pag) => {
    pagination.current = pag.current;
    pagination.pageSize = pag.pageSize;
    loadNews();
};

const isComposing = ref(false);

const triggerSearch = () => {
    if (isComposing.value) return;

    const currentParams = {
        category: formState.category,
        keyword: (formState.keyword || '').trim(),
        dateRange: formState.dateRange ? [...formState.dateRange] : []
    };

    if (JSON.stringify(currentParams) === JSON.stringify(lastSearchedParams.value)) {
        return;
    }

    pagination.current = 1;
    if (viewMode.value === 'infinite') {
        newsList.value = [];
    }
    loadNews();
};

const debouncedSearch = debounce(triggerSearch, 750);

const onCompositionStart = () => {
    isComposing.value = true;
};

const onCompositionEnd = (e) => {
    isComposing.value = false;
    debouncedSearch();
};

watch(
  () => formState.keyword,
  (newVal, oldVal) => {
    if (isComposing.value) return;
    debouncedSearch();
  }
);

watch(
  () => [formState.category, formState.dateRange],
  () => {
    triggerSearch();
  },
  { deep: true }
);

const fetchNewFeeds = async () => {
    try {
        await axios.post('/api/news/fetch');
        message.info("已送出刷新請求，請稍候...");
    } catch (e) {
        console.error(e);
        message.error("刷新請求失敗");
    }
}

watch(
    () => newsStore.lastUpdate,
    (newVal, oldVal) => {
        if (newVal > oldVal) {
            pagination.current = 1;
            loadNews();
        }
    }
);

const showDetail = async (record) => {
    selectedNews.value = record;
    modalVisible.value = true;
    comments.value = []; 
    if (record.id) {
        try {
            const res = await axios.get(`/api/comments/${record.id}`);
            comments.value = res.data;
        } catch (e) {
            console.error(e);
        }
    }
}

const fetchFollows = async () => {
    if (!isLoggedIn.value) return;
    try {
        const res = await axios.get('/api/follows');
        followedNewsIds.value = res.data.map(n => n.id);
    } catch (e) {
        console.error(e);
    }
}

const shareNews = (item) => {
    if (navigator.clipboard) {
        navigator.clipboard.writeText(item.link).then(() => {
            message.success('已複製新聞連結喵！🐈');
        }).catch(() => {
            message.error('複製連結失敗');
        });
    } else {
        message.success('分享連結: ' + item.link);
    }
};

const toggleFollow = async (record) => {
    if (!isLoggedIn.value) {
        message.warning('請先登入才能收藏新聞喔喵！');
        return;
    }
    const isFollowed = followedNewsIds.value.includes(record.id);
    try {
        if (isFollowed) {
             await axios.delete(`/api/follows/${record.id}`);
             followedNewsIds.value = followedNewsIds.value.filter(id => id !== record.id);
        } else {
             await axios.post(`/api/follows/${record.id}`);
             followedNewsIds.value.push(record.id);
        }
    } catch (e) {
        console.error(e);
    }
}

const submitComment = async () => {
    if (!newComment.value.trim()) return;
    sendingComment.value = true;
    try {
        await axios.post(`/api/comments/${selectedNews.value.id}`, { content: newComment.value });
        newComment.value = '';
        const res = await axios.get(`/api/comments/${selectedNews.value.id}`);
        comments.value = res.data;
    } catch (e) {
        console.error(e);
    } finally {
        sendingComment.value = false;
    }
}

const sanitize = (html) => {
    return html; 
}

onMounted(() => {
    if (window.innerWidth <= 768) {
        viewMode.value = 'infinite';
    }
    
    window.addEventListener('resize', () => {
        if (window.innerWidth <= 768 && viewMode.value !== 'infinite') {
            viewMode.value = 'infinite';
            pagination.current = 1;
            loadNews();
        }
    });

    loadNews();
    if (isLoggedIn.value) {
        fetchFollows();
    }
    window.addEventListener('scroll', handleScroll);
});

onUnmounted(() => {
    window.removeEventListener('scroll', handleScroll);
});
</script>

<style scoped>
.home-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 16px;
}

.page-title {
  margin-top: 20px;
  margin-bottom: 20px;
}

.filter-card {
  margin-bottom: 20px;
}

.skeleton-container {
  padding: 20px 0;
}

.news-content :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 8px;
  margin: 10px 0;
}

.news-content :deep(p) {
  line-height: 1.8;
  font-size: 16px;
  margin-bottom: 16px;
  color: #333;
}

/* AntD Card style resets representing the desired format */

/* ensure body stays full height pushing actions to bottom */

.desktop-only {
  display: block;
}

@media (max-width: 768px) {
  .desktop-only {
    display: none !important;
  }
  
  .home-container {
    padding: 0;
  }

  .page-title {
    margin-left: 12px;
    margin-top: 12px;
  }

  .filter-card, .result-card {
    border-radius: 0;
    border-left: none;
    border-right: none;
  }
}

.card-list-container {
    padding-top: 10px;
}

.beautiful-card {
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
  border-radius: 8px;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.beautiful-card :deep(.ant-card-header) {
  border-bottom: none;
  padding-bottom: 0px;
  padding-top: 8px;
  min-height: auto;
}

.beautiful-card-header-title {
  font-size: 14px;
  font-weight: 500;
  color: #696FC7;
}

.beautiful-card :deep(.ant-card-body) {
  padding-top: 12px;
  flex-grow: 1;
  display: flex;
  flex-direction: column;
}

.beautiful-cover-image {
  max-height: 200px;
  object-fit: contain;
  width: 100%;
  background: #fafafa;
  margin-top: 8px;
}

.beautiful-card-title {
  white-space: normal;
  line-height: 1.5;
  font-size: 16px;
  font-weight: 500;
  display: block;
}

.beautiful-card-desc {
  font-size: 12px;
  color: #999;
}

</style>
