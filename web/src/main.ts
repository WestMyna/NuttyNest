import { createApp } from 'vue'
import { createPinia } from 'pinia'
import '@fontsource/nunito/latin-600.css'
import '@fontsource/nunito/latin-800.css'
import './styles/tokens.css'
import './styles/typography.css'
import './styles/reset.css'
import './styles/spec.css'
import App from './App.vue'
import { router } from './router'
import { applyViewportOverrides } from './stores/urlFlag'
import { useFontScaleStore } from './stores/fontScale'

applyViewportOverrides()

const pinia = createPinia()
const app = createApp(App).use(pinia).use(router)

/* 字号档位要在首帧之前把 --fs 写上，否则会先按标准档排一遍版再跳档 */
useFontScaleStore(pinia)

app.mount('#app')
