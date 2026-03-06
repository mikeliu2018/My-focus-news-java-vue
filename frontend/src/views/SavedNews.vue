<template>
  <div>
    <a-typography-title :level="2">我的關注</a-typography-title>

    <a-card title="關注清單">
      <a-table
        :columns="columns"
        :data-source="newsList"
        :loading="loading"
        row-key="id"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'image'">
             <img v-if="record.image" :src="record.image" style="max-height: 80px; max-width: 120px;" />
             <span v-else>-</span>
          </template>
          <template v-else-if="column.key === 'title'">
             <a :href="record.link" target="_blank">{{ record.title }}</a>
          </template>
           <template v-else-if="column.key === 'action'">
            <a-button type="primary" size="small" @click="showDetail(record)">詳細</a-button>
            <a-button 
                type="text" 
                size="small" 
                @click="unfollow(record)" 
                style="color: red"
            >
                <template #icon>
                    <DeleteOutlined />
                </template>
            </a-button>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-drawer
        v-model:open="drawerOpen"
        :title="selectedNews?.title"
        width="500"
        placement="right"
    >
        <div v-if="selectedNews">
            <p style="color: grey">{{ selectedNews.gmdate }} | {{ selectedNews.category }}</p>
            <img v-if="selectedNews.image" :src="selectedNews.image" style="width: 100%; margin-bottom: 20px;" />
            <div v-html="selectedNews.content"></div>
            <div style="margin-top: 20px;">
                <a :href="selectedNews.link" target="_blank">閱讀全文</a>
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

            <div style="margin-top: 20px;">
                <a-textarea v-model:value="newComment" placeholder="輸入您的評論..." :rows="4" />
                <a-button type="primary" style="margin-top: 10px;" :loading="sendingComment" @click="submitComment">發表評論</a-button>
            </div>
        </div>
    </a-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import axios from 'axios';
import { DeleteOutlined } from '@ant-design/icons-vue';

const columns = [
  { title: '類別', dataIndex: 'category', key: 'category', width: 100 },
  { title: '參考照片', key: 'image', width: 150 },
  { title: '標題', dataIndex: 'title', key: 'title' },
  { title: '發佈時間', dataIndex: 'gmdate', key: 'gmdate', width: 200 },
  { title: '操作', key: 'action', width: 120 },
];

const newsList = ref([]);
const loading = ref(false);
const drawerOpen = ref(false);
const selectedNews = ref(null);
const comments = ref([]);
const newComment = ref('');
const sendingComment = ref(false);

const loadFollowedNews = async () => {
    loading.value = true;
    try {
        const response = await axios.get('/api/follows');
        newsList.value = response.data.map(item => ({
            ...item,
            gmdate: item.gmdate ? new Date(item.gmdate).toLocaleString() : ''
        }));
    } catch (e) {
        console.error(e);
    } finally {
        loading.value = false;
    }
};

const unfollow = async (record) => {
    try {
        await axios.delete(`/api/follows/${record.id}`);
        newsList.value = newsList.value.filter(item => item.id !== record.id);
    } catch (e) {
        console.error(e);
    }
};

const showDetail = async (record) => {
    selectedNews.value = record;
    drawerOpen.value = true;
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

onMounted(() => {
    loadFollowedNews();
});
</script>
