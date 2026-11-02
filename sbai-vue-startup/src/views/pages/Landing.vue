<script setup>
import FeaturesWidget from '@/components/landing/FeaturesWidget.vue';
import FooterWidget from '@/components/landing/FooterWidget.vue';
import HeaderWidget from '@/components/landing/HeaderWidget.vue';
import MeetWidget from '@/components/landing/MeetWidget.vue';
import PricingWidget from '@/components/landing/PricingWidget.vue';
</script>

<template>
    <div id="home" class="landing-container" style="background: #100e23">
        <HeaderWidget />
        <MeetWidget />

        <div class="clip-background bg-gray-900 relative">
            <div class="landing-wrapper clip-path !px-12 !pb-20 absolute w-full" style="color: #44486d; background: linear-gradient(180deg, #f4f8fb 17.13%, #eeeefa 65.89%)">
                <FeaturesWidget />
                <PricingWidget />
                <FooterWidget />
            </div>
        </div>
    </div>
</template>

<style lang="scss">
.landing-container {
    .landing-wrapper-back {
        margin-top: calc(((100vw * 0.09719) * -1) - 300px);
        padding: calc((100vw * 0.09719) * 4) - ((100vw * 0.09719) - (100vw * 0.09719)) 0 4em;
    }
}

@media screen and (max-width: 991px) {
    .landing-container {
        .landing-wrapper-back {
            display: none;
        }

        .landing-wrapper {
            padding: 2.5rem 3rem !important;

            &.clip-path {
                clip-path: none;
                margin-top: 0;
            }
        }
    }
}

.clip-path {
    position: relative;
    margin-top: calc(((100vw * 0.09719) * -1) - 300px);
    padding: calc((100vw * 0.09719) * 4) - ((100vw * 0.09719) - (100vw * 0.09719)) 0 4em;
    clip-path: polygon(0% 18%, 100% 0%, 100% 100%, 0% 100%);
    -webkit-clip-path: polygon(0% 18%, 100% 0%, 100% 100%, 0% 100%);
}

@media screen and (min-width: 1960px) {
    .landing-container {
        .header-menu-container,
        .header-text,
        .header-features,
        .landing-back,
        .features,
        .pricing,
        .footer {
            width: 1504px !important;
            margin-left: auto !important;
            margin-right: auto !important;
        }
    }
}
</style>
