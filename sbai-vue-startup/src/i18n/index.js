import { reactive, computed } from 'vue';
import zh from '@/locales/zh.json';
import en from '@/locales/en.json';
import ko from '@/locales/ko.json';
import ja from '@/locales/ja.json';
import zhTW from '@/locales/zh-TW.json';

const messages = { zh, en, ko, ja, 'zh-TW': zhTW };

export const locales = [
    { label: '中文', value: 'zh' },
    { label: 'EN', value: 'en' },
    { label: '한국어', value: 'ko' },
    { label: '日本語', value: 'ja' },
    { label: '繁體中文', value: 'zh-TW' }
];

const saved = localStorage.getItem('locale') || 'zh';
const state = reactive({ locale: saved });

export function setLocale(locale) {
    if (!messages[locale]) return;
    state.locale = locale;
    localStorage.setItem('locale', locale);
}

export function getLocale() {
    return state.locale;
}

export function t(key, params) {
    const keys = key.split('.');
    let val = messages[state.locale];
    for (const k of keys) {
        if (val && typeof val === 'object') val = val[k];
        else return key;
    }
    let result = typeof val === 'string' ? val : key;
    if (params) {
        for (const [k, v] of Object.entries(params)) {
            result = result.split(`{${k}}`).join(String(v));
        }
    }
    return result;
}

export function useTranslate() {
    return {
        locale: computed(() => state.locale),
        setLocale,
        t
    };
}
