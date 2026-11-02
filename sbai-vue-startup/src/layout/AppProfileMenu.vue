<script setup>
import { useLayout } from '@/layout/composables/layout';
import { t } from '@/i18n';

const date = new Date();

const { layoutState } = useLayout();
</script>

<template>
    <Drawer v-model:visible="layoutState.rightMenuVisible" :header="t('profile.header')" position="right" class="layout-profile-sidebar !w-full sm:!w-[28rem]" :class="{ 'layout-rightmenu-active': layoutState.rightMenuActive }">
        <div class="layout-rightmenu h-full overflow-y-auto overflow-x-hidden">
            <div class="flex flex-col items-center" style="padding: 4.5rem 0 2rem 0">
                <div class="flex flex-col items-center mb-6">
                    <img src="/layout/images/avatar/gene.png" alt="Super Business Artificial Intelligence" class="user-image" />
                    <span class="user-name text-2xl text-center block mt-6 mb-1">Gene Russell</span>
                    <span class="user-number">(406) 555-0120</span>
                </div>
                <div class="flex items-center py-6 px-4 gap-8">
                    <div class="in-progress font-medium flex flex-col items-center">
                        <span class="task-number text-red-500 flex justify-center items-center rounded" style="background: rgba(255, 255, 255, 0.05); padding: 9px; width: 50px; height: 50px; font-size: 30px">23</span>
                        <span class="task-name block mt-4">{{ t('profile.progress') }}</span>
                    </div>
                    <div class="font-medium flex flex-col items-center">
                        <a class="task-number flex justify-center items-center rounded" style="background: rgba(255, 255, 255, 0.05); padding: 9px; width: 50px; height: 50px; font-size: 30px">6</a>
                        <span class="task-name block mt-4">{{ t('profile.overdue') }}</span>
                    </div>
                    <div class="font-medium flex flex-col items-center">
                        <a class="task-number flex justify-center items-center rounded" style="background: rgba(255, 255, 255, 0.05); padding: 9px; width: 50px; height: 50px; font-size: 30px">38</a>
                        <span class="task-name block mt-4">{{ t('profile.allDeals') }}</span>
                    </div>
                </div>
            </div>
            <div>
                <Calendar v-model="date" inline class="w-full p-0"></Calendar>
            </div>
            <div class="mt-8">
                <span>14 Sunday, Jun 2025</span>
                <ul class="list-none overflow-hidden p-0 m-0">
                    <li class="mt-4 rounded py-2 px-4" style="background: rgba(255, 255, 255, 0.05)">
                        <span class="block font-semibold text-surface-500 dark:text-surface-400">1:00 PM - 2:00 PM</span>
                        <span class="block mt-2">{{ t('profile.meeting1') }}</span>
                    </li>
                    <li class="mt-4 rounded py-2 px-4" style="background: rgba(255, 255, 255, 0.05)">
                        <span class="block font-semibold text-surface-500 dark:text-surface-400">2:00 PM - 3:00 PM</span>
                        <span class="block mt-2">{{ t('profile.teamSync') }}</span>
                    </li>
                    <li class="mt-4 rounded py-2 px-4" style="background: rgba(255, 255, 255, 0.05)">
                        <span class="block font-semibold text-surface-500 dark:text-surface-400">5:00 PM - 6:00 PM</span>
                        <span class="block mt-2">{{ t('profile.teamSync') }}</span>
                    </li>
                    <li class="mt-4 rounded py-2 px-4" style="background: rgba(255, 255, 255, 0.05)">
                        <span class="block font-semibold text-surface-500 dark:text-surface-400">7:00 PM - 7:30 PM</span>
                        <span class="block mt-2">{{ t('profile.meeting2') }}</span>
                    </li>
                </ul>
            </div>
        </div>
    </Drawer>
</template>
