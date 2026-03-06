import { defineStore } from 'pinia';
import { ref } from 'vue';
import { message } from 'ant-design-vue';

export const useNewsStore = defineStore('news', () => {
    const isFetching = ref(false);
    const eventSource = ref(null);
    const lastUpdate = ref(0); // Timestamp to trigger watchers

    const connectSSE = () => {
        if (eventSource.value) return;

        console.log("Initializing SSE Connection...");
        eventSource.value = new EventSource('/api/news/stream');

        eventSource.value.onopen = () => {
            console.log("SSE Connected");
        };

        eventSource.value.addEventListener('refresh-status', (event) => {
            console.log("SSE refresh-status:", event.data);
            if (event.data === 'start') {
                isFetching.value = true;
                message.loading({ content: '新聞同步中...', key: 'syncing' });
            }
        });

        eventSource.value.addEventListener('refresh-completed', (event) => {
            isFetching.value = false;
            
            let msgContent = '新聞同步完成！';
            const count = parseInt(event.data);
            
            if (!isNaN(count)) {
                msgContent = count > 0 
                    ? `同步完成！新增 ${count} 則新聞`
                    : `同步完成！目前已是最新狀態`;
            }
            
            message.success({ content: msgContent, key: 'syncing', duration: 3 });
            lastUpdate.value = Date.now(); // Signal components to reload
        });

        eventSource.value.addEventListener('feed-status', (event) => {
            console.log("SSE feed-status:", event.data);
            // Show ephemeral message for each feed
            message.info({ content: event.data, key: 'feed-status', duration: 1.5 });
        });

        eventSource.value.onerror = (err) => {
            console.error("SSE Error:", err);
            if (eventSource.value) {
                eventSource.value.close();
                eventSource.value = null;
            }
            // Simple retry after 5s
            setTimeout(connectSSE, 5000);
        };
    };

    const closeSSE = () => {
        if (eventSource.value) {
            eventSource.value.close();
            eventSource.value = null;
        }
    };

    return {
        isFetching,
        lastUpdate,
        connectSSE,
        closeSSE
    };
});
