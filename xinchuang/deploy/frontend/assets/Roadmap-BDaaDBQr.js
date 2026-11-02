import{B as x,aq as b,h as k}from"./primevue-BAwVUczX.js";import{o as c,f as d,F as _,x as y,m as a,h as o,r as p,a as $,b as w,t as s,Y as h,s as z,q as u}from"./vendor-BH-MJspk.js";import{_ as T,t as n}from"./index-BTErLO6G.js";var O=({dt:e})=>`
.p-timeline {
    display: flex;
    flex-grow: 1;
    flex-direction: column;
    direction: ltr;
}

.p-timeline-left .p-timeline-event-opposite {
    text-align: right;
}

.p-timeline-left .p-timeline-event-content {
    text-align: left;
}

.p-timeline-right .p-timeline-event {
    flex-direction: row-reverse;
}

.p-timeline-right .p-timeline-event-opposite {
    text-align: left;
}

.p-timeline-right .p-timeline-event-content {
    text-align: right;
}

.p-timeline-vertical.p-timeline-alternate .p-timeline-event:nth-child(even) {
    flex-direction: row-reverse;
}

.p-timeline-vertical.p-timeline-alternate .p-timeline-event:nth-child(odd) .p-timeline-event-opposite {
    text-align: right;
}

.p-timeline-vertical.p-timeline-alternate .p-timeline-event:nth-child(odd) .p-timeline-event-content {
    text-align: left;
}

.p-timeline-vertical.p-timeline-alternate .p-timeline-event:nth-child(even) .p-timeline-event-opposite {
    text-align: left;
}

.p-timeline-vertical.p-timeline-alternate .p-timeline-event:nth-child(even) .p-timeline-event-content {
    text-align: right;
}

.p-timeline-vertical .p-timeline-event-opposite,
.p-timeline-vertical .p-timeline-event-content {
    padding: ${e("timeline.vertical.event.content.padding")};
}

.p-timeline-vertical .p-timeline-event-connector {
    width: ${e("timeline.event.connector.size")};
}

.p-timeline-event {
    display: flex;
    position: relative;
    min-height: ${e("timeline.event.min.height")};
}

.p-timeline-event:last-child {
    min-height: 0;
}

.p-timeline-event-opposite {
    flex: 1;
}

.p-timeline-event-content {
    flex: 1;
}

.p-timeline-event-separator {
    flex: 0;
    display: flex;
    align-items: center;
    flex-direction: column;
}

.p-timeline-event-marker {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    position: relative;
    align-self: baseline;
    border-width: ${e("timeline.event.marker.border.width")};
    border-style: solid;
    border-color: ${e("timeline.event.marker.border.color")};
    border-radius: ${e("timeline.event.marker.border.radius")};
    width: ${e("timeline.event.marker.size")};
    height: ${e("timeline.event.marker.size")};
    background: ${e("timeline.event.marker.background")};
}

.p-timeline-event-marker::before {
    content: " ";
    border-radius: ${e("timeline.event.marker.content.border.radius")};
    width: ${e("timeline.event.marker.content.size")};
    height:${e("timeline.event.marker.content.size")};
    background: ${e("timeline.event.marker.content.background")};
}

.p-timeline-event-marker::after {
    content: " ";
    position: absolute;
    width: 100%;
    height: 100%;
    border-radius: ${e("timeline.event.marker.border.radius")};
    box-shadow: ${e("timeline.event.marker.content.inset.shadow")};
}

.p-timeline-event-connector {
    flex-grow: 1;
    background: ${e("timeline.event.connector.color")};
}

.p-timeline-horizontal {
    flex-direction: row;
}

.p-timeline-horizontal .p-timeline-event {
    flex-direction: column;
    flex: 1;
}

.p-timeline-horizontal .p-timeline-event:last-child {
    flex: 0;
}

.p-timeline-horizontal .p-timeline-event-separator {
    flex-direction: row;
}

.p-timeline-horizontal .p-timeline-event-connector {
    width: 100%;
    height: ${e("timeline.event.connector.size")};
}

.p-timeline-horizontal .p-timeline-event-opposite,
.p-timeline-horizontal .p-timeline-event-content {
    padding: ${e("timeline.horizontal.event.content.padding")};
}

.p-timeline-horizontal.p-timeline-alternate .p-timeline-event:nth-child(even) {
    flex-direction: column-reverse;
}

.p-timeline-bottom .p-timeline-event {
    flex-direction: column-reverse;
}
`,C={root:function(l){var r=l.props;return["p-timeline p-component","p-timeline-"+r.align,"p-timeline-"+r.layout]},event:"p-timeline-event",eventOpposite:"p-timeline-event-opposite",eventSeparator:"p-timeline-event-separator",eventMarker:"p-timeline-event-marker",eventConnector:"p-timeline-event-connector",eventContent:"p-timeline-event-content"},S=x.extend({name:"timeline",style:O,classes:C}),B={name:"BaseTimeline",extends:k,props:{value:null,align:{mode:String,default:"left"},layout:{mode:String,default:"vertical"},dataKey:null},style:S,provide:function(){return{$pcTimeline:this,$parentInstance:this}}},f={name:"Timeline",extends:B,inheritAttrs:!1,methods:{getKey:function(l,r){return this.dataKey?b(l,this.dataKey):r},getPTOptions:function(l,r){return this.ptm(l,{context:{index:r,count:this.value.length}})}}};function F(e,l,r,g,v,t){return c(),d("div",a({class:e.cx("root")},e.ptmi("root")),[(c(!0),d(_,null,y(e.value,function(m,i){return c(),d("div",a({key:t.getKey(m,i),class:e.cx("event"),ref_for:!0},t.getPTOptions("event",i)),[o("div",a({class:e.cx("eventOpposite",{index:i}),ref_for:!0},t.getPTOptions("eventOpposite",i)),[p(e.$slots,"opposite",{item:m,index:i})],16),o("div",a({class:e.cx("eventSeparator"),ref_for:!0},t.getPTOptions("eventSeparator",i)),[p(e.$slots,"marker",{item:m,index:i},function(){return[o("div",a({class:e.cx("eventMarker"),ref_for:!0},t.getPTOptions("eventMarker",i)),null,16)]}),i!==e.value.length-1?p(e.$slots,"connector",{key:0,item:m,index:i},function(){return[o("div",a({class:e.cx("eventConnector"),ref_for:!0},t.getPTOptions("eventConnector",i)),null,16)]}):$("",!0)],16),o("div",a({class:e.cx("eventContent"),ref_for:!0},t.getPTOptions("eventContent",i)),[p(e.$slots,"content",{item:m,index:i})],16)],16)}),128))],16)}f.render=F;const P={class:"card p-6"},K={class:"text-2xl font-bold mb-6"},M={class:"text-color-secondary mb-6"},N={class:"card shadow-1 p-4"},V={class:"font-semibold text-lg mb-2"},q={class:"text-sm text-color-secondary mb-2"},A={class:"text-color"},D={class:"text-color-secondary"},I={__name:"Roadmap",setup(e){const l=w([{status:n("roadmap.milestones.phase1.title"),date:n("roadmap.milestones.phase1.date"),icon:"pi pi-verified",color:"#4CAF50",content:n("roadmap.milestones.phase1.detail")},{status:n("roadmap.milestones.phase2.title"),date:n("roadmap.milestones.phase2.date"),icon:"pi pi-chart-line",color:"#2196F3",content:n("roadmap.milestones.phase2.detail")},{status:n("roadmap.milestones.phase3.title"),date:n("roadmap.milestones.phase3.date"),icon:"pi pi-bolt",color:"#FF9800",content:n("roadmap.milestones.phase3.detail")},{status:n("roadmap.milestones.phase4.title"),date:n("roadmap.milestones.phase4.date"),icon:"pi pi-star",color:"#9C27B0",content:n("roadmap.milestones.phase4.detail")}]);return(r,g)=>{const v=f;return c(),d("div",P,[o("h2",K,s(h(n)("roadmap.title")),1),o("p",M,s(h(n)("roadmap.subtitle")),1),z(v,{value:l.value,align:"alternate",class:"customized-timeline"},{content:u(t=>[o("div",N,[o("div",V,s(t.item.status),1),o("div",q,s(t.item.date),1),o("div",A,s(t.item.content),1)])]),opposite:u(t=>[o("small",D,s(t.item.date),1)]),_:1},8,["value"])])}}},L=T(I,[["__scopeId","data-v-9afc0e28"]]);export{L as default};
