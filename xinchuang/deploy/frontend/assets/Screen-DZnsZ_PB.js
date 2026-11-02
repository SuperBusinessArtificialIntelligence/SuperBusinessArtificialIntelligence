import{B as _,h as $,s as w,b as S}from"./primevue-BAwVUczX.js";import{o as n,f as t,m as v,h as s,b as u,e as B,t as c,Y as o,s as f,F as C,x as D,q as F,c as P,a as j}from"./vendor-BH-MJspk.js";import{l as z}from"./dashboards-CbBvG7_i.js";import{_ as N}from"./DashboardRuntime-HYE8U5Bw.js";import{t as l}from"./index-BTErLO6G.js";import"./request-DX0aM3wl.js";import"./axios-Bie5rgBU.js";import"./chartOptions-BqlnRYy9.js";import"./echarts-Do7ry4Hd.js";import"./index-CWnxirmK.js";var O=({dt:e})=>`
.p-progressspinner {
    position: relative;
    margin: 0 auto;
    width: 100px;
    height: 100px;
    display: inline-block;
}

.p-progressspinner::before {
    content: "";
    display: block;
    padding-top: 100%;
}

.p-progressspinner-spin {
    height: 100%;
    transform-origin: center center;
    width: 100%;
    position: absolute;
    top: 0;
    bottom: 0;
    left: 0;
    right: 0;
    margin: auto;
    animation: p-progressspinner-rotate 2s linear infinite;
}

.p-progressspinner-circle {
    stroke-dasharray: 89, 200;
    stroke-dashoffset: 0;
    stroke: ${e("progressspinner.colorOne")};
    animation: p-progressspinner-dash 1.5s ease-in-out infinite, p-progressspinner-color 6s ease-in-out infinite;
    stroke-linecap: round;
}

@keyframes p-progressspinner-rotate {
    100% {
        transform: rotate(360deg);
    }
}
@keyframes p-progressspinner-dash {
    0% {
        stroke-dasharray: 1, 200;
        stroke-dashoffset: 0;
    }
    50% {
        stroke-dasharray: 89, 200;
        stroke-dashoffset: -35px;
    }
    100% {
        stroke-dasharray: 89, 200;
        stroke-dashoffset: -124px;
    }
}
@keyframes p-progressspinner-color {
    100%,
    0% {
        stroke: ${e("progressspinner.colorOne")};
    }
    40% {
        stroke: ${e("progressspinner.colorTwo")};
    }
    66% {
        stroke: ${e("progressspinner.colorThree")};
    }
    80%,
    90% {
        stroke: ${e("progressspinner.colorFour")};
    }
}
`,V={root:"p-progressspinner",spin:"p-progressspinner-spin",circle:"p-progressspinner-circle"},W=_.extend({name:"progressspinner",style:O,classes:V}),E={name:"BaseProgressSpinner",extends:$,props:{strokeWidth:{type:String,default:"2"},fill:{type:String,default:"none"},animationDuration:{type:String,default:"2s"}},style:W,provide:function(){return{$pcProgressSpinner:this,$parentInstance:this}}},k={name:"ProgressSpinner",extends:E,inheritAttrs:!1,computed:{svgStyle:function(){return{"animation-duration":this.animationDuration}}}},I=["fill","stroke-width"];function M(e,d,p,m,h,g){return n(),t("div",v({class:e.cx("root"),role:"progressbar"},e.ptmi("root")),[(n(),t("svg",v({class:e.cx("spin"),viewBox:"25 25 50 50",style:g.svgStyle},e.ptm("spin")),[s("circle",v({class:e.cx("circle"),cx:"50",cy:"50",r:"20",fill:e.fill,"stroke-width":e.strokeWidth,strokeMiterlimit:"10"},e.ptm("circle")),null,16,I)],16))],16)}k.render=M;const T={class:"w-full min-h-screen bg-slate-900 p-2 md:p-4"},q={class:"flex items-center justify-between mb-4"},A={class:"text-xl font-bold text-white"},L={key:0,class:"flex flex-col items-center justify-center py-20"},R={class:"text-white text-sm"},U={key:1,class:"grid grid-cols-1 md:grid-cols-3 gap-3"},Y=["onClick"],G={class:"font-semibold"},H={class:"text-sm text-surface-500"},J={key:1,class:"col-span-full text-center text-white py-12"},K={class:"flex justify-end mt-2"},le={__name:"Screen",setup(e){const d=u([]),p=u(!1),m=u(null),h=u(!0);function g(i){m.value=i.id,p.value=!0}function x(){document.fullscreenElement&&document.exitFullscreen()}return B(async()=>{try{const i=await z();d.value=i.data||[]}catch(i){console.error(i)}finally{h.value=!1}}),(i,a)=>{const y=w,b=S;return n(),t("div",T,[s("div",q,[s("h2",A,c(o(l)("screen.title")),1),f(y,{label:o(l)("screen.exit"),severity:"secondary",size:"small",icon:"pi pi-external-link",onClick:x},null,8,["label"])]),h.value?(n(),t("div",L,[f(o(k),{class:"mb-4"}),s("p",R,c(o(l)("screen.loading")),1)])):(n(),t("div",U,[d.value.length>0?(n(!0),t(C,{key:0},D(d.value,r=>(n(),t("div",{key:r.id,class:"card cursor-pointer hover:border-primary-500 transition",onClick:Q=>g(r)},[s("div",G,c(r.title||r.name||"#"+r.id),1),s("div",H,c(o(l)("screen.clickOpen")),1)],8,Y))),128)):(n(),t("div",J,[a[2]||(a[2]=s("i",{class:"pi pi-inbox text-4xl mb-3 opacity-50"},null,-1)),s("p",null,c(o(l)("screen.noDashboards")),1)]))])),f(b,{visible:p.value,"onUpdate:visible":a[1]||(a[1]=r=>p.value=r),modal:"",style:{width:"92vw",maxWidth:"1600px"},closable:!1,maximizable:""},{default:F(()=>[m.value?(n(),P(N,{key:0,"dashboard-id":m.value,mode:"view"},null,8,["dashboard-id"])):j("",!0),s("div",K,[f(y,{label:o(l)("screen.close"),severity:"secondary",size:"small",onClick:a[0]||(a[0]=r=>p.value=!1)},null,8,["label"])])]),_:1},8,["visible"])])}}};export{le as default};
