import{s as b}from"./index-CmdMcLqJ.js";import{s as m}from"./index-BQMeHTZ1.js";import{B as f,s as $,a0 as y,L as v,h as a,b as d,d as r,M as t,C as o,e as B,E as i,n as w,j as c,w as g,D as k,f as P,q as C,O as D,aq as A,G as S}from"./index-MA1MvVZp.js";var L=({dt:e})=>`
.p-panel {
    border: 1px solid ${e("panel.border.color")};
    border-radius: ${e("panel.border.radius")};
    background: ${e("panel.background")};
    color: ${e("panel.color")};
}

.p-panel-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: ${e("panel.header.padding")};
    background: ${e("panel.header.background")};
    color: ${e("panel.header.color")};
    border-style: solid;
    border-width: ${e("panel.header.border.width")};
    border-color: ${e("panel.header.border.color")};
    border-radius: ${e("panel.header.border.radius")};
}

.p-panel-toggleable .p-panel-header {
    padding: ${e("panel.toggleable.header.padding")};
}

.p-panel-title {
    line-height: 1;
    font-weight: ${e("panel.title.font.weight")};
}

.p-panel-content {
    padding: ${e("panel.content.padding")};
}

.p-panel-footer {
    padding: ${e("panel.footer.padding")};
}
`,E={root:function(n){var p=n.props;return["p-panel p-component",{"p-panel-toggleable":p.toggleable}]},header:"p-panel-header",title:"p-panel-title",headerActions:"p-panel-header-actions",pcToggleButton:"p-panel-toggle-button",contentContainer:"p-panel-content-container",content:"p-panel-content",footer:"p-panel-footer"},I=f.extend({name:"panel",style:L,classes:E}),K={name:"BasePanel",extends:S,props:{header:String,toggleable:Boolean,collapsed:Boolean,toggleButtonProps:{type:Object,default:function(){return{severity:"secondary",text:!0,rounded:!0}}}},style:I,provide:function(){return{$pcPanel:this,$parentInstance:this}}},T={name:"Panel",extends:K,inheritAttrs:!1,emits:["update:collapsed","toggle"],data:function(){return{d_collapsed:this.collapsed}},watch:{collapsed:function(n){this.d_collapsed=n}},methods:{toggle:function(n){this.d_collapsed=!this.d_collapsed,this.$emit("update:collapsed",this.d_collapsed),this.$emit("toggle",{originalEvent:n,value:this.d_collapsed})},onKeyDown:function(n){(n.code==="Enter"||n.code==="NumpadEnter"||n.code==="Space")&&(this.toggle(n),n.preventDefault())}},computed:{buttonAriaLabel:function(){return this.toggleButtonProps&&this.toggleButtonProps.ariaLabel?this.toggleButtonProps.ariaLabel:this.header}},components:{PlusIcon:m,MinusIcon:b,Button:$},directives:{ripple:y}},N=["id"],j=["id","aria-labelledby"];function M(e,n,p,V,l,s){var u=v("Button");return a(),d("div",o({class:e.cx("root")},e.ptmi("root")),[r("div",o({class:e.cx("header")},e.ptm("header")),[t(e.$slots,"header",{id:e.$id+"_header",class:w(e.cx("title"))},function(){return[e.header?(a(),d("span",o({key:0,id:e.$id+"_header",class:e.cx("title")},e.ptm("title")),B(e.header),17,N)):i("",!0)]}),r("div",o({class:e.cx("headerActions")},e.ptm("headerActions")),[t(e.$slots,"icons"),e.toggleable?(a(),c(u,o({key:0,id:e.$id+"_header",class:e.cx("pcToggleButton"),"aria-label":s.buttonAriaLabel,"aria-controls":e.$id+"_content","aria-expanded":!l.d_collapsed,unstyled:e.unstyled,onClick:s.toggle,onKeydown:s.onKeyDown},e.toggleButtonProps,{pt:e.ptm("pcToggleButton")}),{icon:g(function(h){return[t(e.$slots,e.$slots.toggleicon?"toggleicon":"togglericon",{collapsed:l.d_collapsed},function(){return[(a(),c(k(l.d_collapsed?"PlusIcon":"MinusIcon"),o({class:h.class},e.ptm("pcToggleButton").icon),null,16,["class"]))]})]}),_:3},16,["id","class","aria-label","aria-controls","aria-expanded","unstyled","onClick","onKeydown","pt"])):i("",!0)],16)],16),P(A,o({name:"p-toggleable-content"},e.ptm("transition")),{default:g(function(){return[C(r("div",o({id:e.$id+"_content",class:e.cx("contentContainer"),role:"region","aria-labelledby":e.$id+"_header"},e.ptm("contentContainer")),[r("div",o({class:e.cx("content")},e.ptm("content")),[t(e.$slots,"default")],16),e.$slots.footer?(a(),d("div",o({key:0,class:e.cx("footer")},e.ptm("footer")),[t(e.$slots,"footer")],16)):i("",!0)],16,j),[[D,!l.d_collapsed]])]}),_:3},16)],16)}T.render=M;export{T as s};
