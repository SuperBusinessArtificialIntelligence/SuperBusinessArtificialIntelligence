<script setup>
import { useRouter } from 'vue-router';

const router = useRouter();

function goHome() {
    router.push('/');
}
</script>

<template>
    <div id="footer" class="footer">
        <div class="flex items-center justify-between py-6" style="mix-blend-mode: multiply">
            <div class="flex items-center justify-between">
                <div class="flex items-center cursor-pointer" @click="goHome">
                    <img src="/layout/images/logo/logo-dark.png" alt="Super Business Artificial Intelligence-layout" class="logo" style="height: 32px" />
                    <img src="/layout/images/logo/appname-dark.png" alt="Super Business Artificial Intelligence-layout" class="appname ml-2" style="height: 12px" />
                    <span class="text-gray-700 opacity-70" style="margin-left: 2.5rem">Copyright - PrimeTek</span>
                </div>
            </div>
            <div class="footer-right-elements flex items-center justify-between">
                <a class="contact-icons cursor-pointer">
                    <i class="pi pi-github text-gray-700 hover:text-gray-900 mr-4 !text-xl"></i>
                </a>

                <a class="contact-icons cursor-pointer">
                    <i class="pi pi-twitter text-gray-700 hover:text-gray-900 mr-4 !text-xl"></i>
                </a>
            </div>
        </div>

        <div class="flex items-center pt-8">
            <div class="newsletter">
                <span class="header font-medium text-xl opacity-60">Newsletter</span>
                <p class="font-medium opacity-60 mb-4">Join our newsletter to get notification about the new features</p>
                <InputGroup>
                    <InputText type="text" placeholder="Enter your email address" />
                    <Button class="join-button !bg-slate-500" severity="secondary" text outlined label="Join" :pt="{ label: '!text-slate-100' }"> </Button>
                </InputGroup>
            </div>
        </div>
    </div>
</template>

<style lang="scss">
#footer {
    .newsletter {
        input {
            background: #efeffb;
            mix-blend-mode: multiply;
            opacity: 0.8;
            color: #44486d;
            border-radius: 8px 0 0 8px;
            border-color: transparent;
            padding: 0.714rem 1rem;
            min-width: 400px;

            &::placeholder {
                font-weight: 500;
                font-size: 14px;
                line-height: 17px;
                color: #44486d;
                mix-blend-mode: multiply;
                opacity: 0.25;
            }
        }
    }
}

@media screen and (max-width: 991px) {
    #footer {
        .newsletter {
            p,
            input {
                min-width: auto;
                max-width: 300px;
            }
        }
    }
}

@media screen and (min-width: 1960px) {
    .footer {
        width: 1504px !important;
        margin-left: auto !important;
        margin-right: auto !important;
    }
}
</style>
