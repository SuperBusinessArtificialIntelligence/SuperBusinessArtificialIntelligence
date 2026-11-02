import{s as Se}from"./index-DzbT8TMN.js";import{s as $e}from"./index-CEaMW9WL.js";import{s as Ce}from"./index-vG_6KWBh.js";import{B as Oe,a3 as z,a5 as F,a7 as Le,a8 as Ie,A as Te,ag as G,ab as Ee,ac as Ve,Y as Ke,ad as Fe,ae as je,af as Pe,aa as Me,z as Ne,ah as B,ak as Ae,al as De,an as Ue,am as xe,a0 as ze,L as H,h as b,b as k,d as m,C as v,M as L,F as T,I as R,e as $,g as W,f as s,n as E,E as V,j as A,D as J,w as h,aq as Be,v as He,as as Re,at as _e,_ as We,m as qe,S as Ye,r as S,o as Ze,t as r,u as y,s as Ge,y as Je}from"./index-MA1MvVZp.js";import{s as Qe}from"./index-58xVMFJ9.js";import{s as Xe}from"./index-CjsuIQGU.js";import{s as et}from"./index-OKy6lf5j.js";import{s as tt}from"./index-D1VoVq3I.js";import{s as nt}from"./index-Vyakg_wR.js";import{s as lt,a as at}from"./index-CSZH-FUD.js";import{s as rt}from"./index-DsN_bGGg.js";import{s as it}from"./index-q53rZd-W.js";import{s as st}from"./index-N2fe_4o1.js";import{s as ot}from"./index-ouYdON9D.js";import{l as dt,g as ct,a as ut,i as pt,u as Q,c as ft}from"./users-BMGt_r3E.js";import"./index-C_kBXH6m.js";import"./index-CmdMcLqJ.js";import"./index-evyQ18pi.js";import"./index-Dk5_plaa.js";import"./index-BQMeHTZ1.js";import"./request-D8WD4phZ.js";var mt=({dt:e})=>`
.p-treeselect {
    display: inline-flex;
    cursor: pointer;
    position: relative;
    user-select: none;
    background: ${e("treeselect.background")};
    border: 1px solid ${e("treeselect.border.color")};
    transition: background ${e("treeselect.transition.duration")}, color ${e("treeselect.transition.duration")}, border-color ${e("treeselect.transition.duration")}, outline-color ${e("treeselect.transition.duration")}, box-shadow ${e("treeselect.transition.duration")};
    border-radius: ${e("treeselect.border.radius")};
    outline-color: transparent;
    box-shadow: ${e("treeselect.shadow")};
}

.p-treeselect:not(.p-disabled):hover {
    border-color: ${e("treeselect.hover.border.color")};
}

.p-treeselect:not(.p-disabled).p-focus {
    border-color: ${e("treeselect.focus.border.color")};
    box-shadow: ${e("treeselect.focus.ring.shadow")};
    outline: ${e("treeselect.focus.ring.width")} ${e("treeselect.focus.ring.style")} ${e("treeselect.focus.ring.color")};
    outline-offset: ${e("treeselect.focus.ring.offset")};
}

.p-treeselect.p-variant-filled {
    background: ${e("treeselect.filled.background")};
}

.p-treeselect.p-variant-filled:not(.p-disabled):hover {
    background: ${e("treeselect.filled.hover.background")};
}

.p-treeselect.p-variant-filled.p-focus {
    background: ${e("treeselect.filled.focus.background")};
}

.p-treeselect.p-invalid {
    border-color: ${e("treeselect.invalid.border.color")};
}

.p-treeselect.p-disabled {
    opacity: 1;
    background: ${e("treeselect.disabled.background")};
}

.p-treeselect-clear-icon {
    position: absolute;
    top: 50%;
    margin-top: -0.5rem;
    color: ${e("treeselect.clear.icon.color")};
    inset-inline-end: ${e("treeselect.dropdown.width")};
}

.p-treeselect-dropdown {
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    background: transparent;
    color: ${e("treeselect.dropdown.color")};
    width: ${e("treeselect.dropdown.width")};
    border-start-end-radius: ${e("border.radius.md")};
    border-end-end-radius: ${e("border.radius.md")};
}

.p-treeselect-label-container {
    overflow: hidden;
    flex: 1 1 auto;
    cursor: pointer;
}

.p-treeselect-label {
    display: flex;
    align-items: center;
    gap: calc(${e("treeselect.padding.y")} / 2);
    white-space: nowrap;
    cursor: pointer;
    overflow: hidden;
    text-overflow: ellipsis;
    padding: ${e("treeselect.padding.y")} ${e("treeselect.padding.x")};
    color: ${e("treeselect.color")};
}

.p-treeselect-label.p-placeholder {
    color: ${e("treeselect.placeholder.color")};
}

.p-treeselect.p-invalid .p-treeselect-label.p-placeholder {
    color: ${e("treeselect.invalid.placeholder.color")};
}

.p-treeselect.p-disabled .p-treeselect-label {
    color: ${e("treeselect.disabled.color")};
}

.p-treeselect-label-empty {
    overflow: hidden;
    visibility: hidden;
}

.p-treeselect .p-treeselect-overlay {
    min-width: 100%;
}

.p-treeselect-overlay {
    position: absolute;
    top: 0;
    left: 0;
    background: ${e("treeselect.overlay.background")};
    color: ${e("treeselect.overlay.color")};
    border: 1px solid ${e("treeselect.overlay.border.color")};
    border-radius: ${e("treeselect.overlay.border.radius")};
    box-shadow: ${e("treeselect.overlay.shadow")};
    overflow: hidden;
}

.p-treeselect-tree-container {
    overflow: auto;
}

.p-treeselect-empty-message {
    padding: ${e("treeselect.empty.message.padding")};
    background: transparent;
}

.p-treeselect-fluid {
    display: flex;
}

.p-treeselect-overlay .p-tree {
    padding: ${e("treeselect.tree.padding")};
}

.p-treeselect-overlay .p-tree-loading {
    min-height: 3rem;
}

.p-treeselect-label .p-chip {
    padding-block-start: calc(${e("treeselect.padding.y")} / 2);
    padding-block-end: calc(${e("treeselect.padding.y")} / 2);
    border-radius: ${e("treeselect.chip.border.radius")};
}

.p-treeselect-label:has(.p-chip) {
    padding: calc(${e("treeselect.padding.y")} / 2) calc(${e("treeselect.padding.x")} / 2);
}

.p-treeselect-sm .p-treeselect-label {
    font-size: ${e("treeselect.sm.font.size")};
    padding-block: ${e("treeselect.sm.padding.y")};
    padding-inline: ${e("treeselect.sm.padding.x")};
}

.p-treeselect-sm .p-treeselect-dropdown .p-icon {
    font-size: ${e("treeselect.sm.font.size")};
    width: ${e("treeselect.sm.font.size")};
    height: ${e("treeselect.sm.font.size")};
}

.p-treeselect-lg .p-treeselect-label {
    font-size: ${e("treeselect.lg.font.size")};
    padding-block: ${e("treeselect.lg.padding.y")};
    padding-inline: ${e("treeselect.lg.padding.x")};
}

.p-treeselect-lg .p-treeselect-dropdown .p-icon {
    font-size: ${e("treeselect.lg.font.size")};
    width: ${e("treeselect.lg.font.size")};
    height: ${e("treeselect.lg.font.size")};
}
`,yt={root:function(t){var n=t.props;return{position:n.appendTo==="self"?"relative":void 0}}},ht={root:function(t){var n=t.instance,l=t.props;return["p-treeselect p-component p-inputwrapper",{"p-treeselect-display-chip":l.display==="chip","p-disabled":l.disabled,"p-invalid":n.$invalid,"p-focus":n.focused,"p-variant-filled":n.$variant==="filled","p-inputwrapper-filled":n.$filled,"p-inputwrapper-focus":n.focused||n.overlayVisible,"p-treeselect-open":n.overlayVisible,"p-treeselect-fluid":n.$fluid,"p-treeselect-sm p-inputfield-sm":l.size==="small","p-treeselect-lg p-inputfield-lg":l.size==="large"}]},labelContainer:"p-treeselect-label-container",label:function(t){var n=t.instance,l=t.props;return["p-treeselect-label",{"p-placeholder":n.label===l.placeholder,"p-treeselect-label-empty":!l.placeholder&&n.emptyValue}]},clearIcon:"p-treeselect-clear-icon",chip:"p-treeselect-chip-item",pcChip:"p-treeselect-chip",dropdown:"p-treeselect-dropdown",dropdownIcon:"p-treeselect-dropdown-icon",panel:"p-treeselect-overlay p-component",treeContainer:"p-treeselect-tree-container",emptyMessage:"p-treeselect-empty-message"},bt=Oe.extend({name:"treeselect",style:mt,classes:ht,inlineStyles:yt}),vt={name:"BaseTreeSelect",extends:_e,props:{options:Array,scrollHeight:{type:String,default:"20rem"},placeholder:{type:String,default:null},tabindex:{type:Number,default:null},selectionMode:{type:String,default:"single"},selectedItemsLabel:{type:String,default:null},maxSelectedLabels:{type:Number,default:null},appendTo:{type:[String,Object],default:"body"},emptyMessage:{type:String,default:null},display:{type:String,default:"comma"},metaKeySelection:{type:Boolean,default:!1},loading:{type:Boolean,default:!1},loadingIcon:{type:String,default:void 0},loadingMode:{type:String,default:"mask"},showClear:{type:Boolean,default:!1},clearIcon:{type:String,default:void 0},filter:{type:Boolean,default:!1},filterBy:{type:[String,Function],default:"label"},filterMode:{type:String,default:"lenient"},filterPlaceholder:{type:String,default:null},filterLocale:{type:String,default:void 0},inputId:{type:String,default:null},inputClass:{type:[String,Object],default:null},inputStyle:{type:Object,default:null},inputProps:{type:null,default:null},panelClass:{type:[String,Object],default:null},panelProps:{type:null,default:null},ariaLabelledby:{type:String,default:null},ariaLabel:{type:String,default:null},expandedKeys:{type:null,default:null}},style:bt,provide:function(){return{$pcTreeSelect:this,$parentInstance:this}}};function j(e){"@babel/helpers - typeof";return j=typeof Symbol=="function"&&typeof Symbol.iterator=="symbol"?function(t){return typeof t}:function(t){return t&&typeof Symbol=="function"&&t.constructor===Symbol&&t!==Symbol.prototype?"symbol":typeof t},j(e)}function _(e,t){var n=typeof Symbol<"u"&&e[Symbol.iterator]||e["@@iterator"];if(!n){if(Array.isArray(e)||(n=ne(e))||t){n&&(e=n);var l=0,c=function(){};return{s:c,n:function(){return l>=e.length?{done:!0}:{done:!1,value:e[l++]}},e:function(i){throw i},f:c}}throw new TypeError(`Invalid attempt to iterate non-iterable instance.
In order to be iterable, non-array objects must have a [Symbol.iterator]() method.`)}var a,p=!0,g=!1;return{s:function(){n=n.call(e)},n:function(){var i=n.next();return p=i.done,i},e:function(i){g=!0,a=i},f:function(){try{p||n.return==null||n.return()}finally{if(g)throw a}}}}function X(e,t){var n=Object.keys(e);if(Object.getOwnPropertySymbols){var l=Object.getOwnPropertySymbols(e);t&&(l=l.filter(function(c){return Object.getOwnPropertyDescriptor(e,c).enumerable})),n.push.apply(n,l)}return n}function ee(e){for(var t=1;t<arguments.length;t++){var n=arguments[t]!=null?arguments[t]:{};t%2?X(Object(n),!0).forEach(function(l){gt(e,l,n[l])}):Object.getOwnPropertyDescriptors?Object.defineProperties(e,Object.getOwnPropertyDescriptors(n)):X(Object(n)).forEach(function(l){Object.defineProperty(e,l,Object.getOwnPropertyDescriptor(n,l))})}return e}function gt(e,t,n){return(t=wt(t))in e?Object.defineProperty(e,t,{value:n,enumerable:!0,configurable:!0,writable:!0}):e[t]=n,e}function wt(e){var t=kt(e,"string");return j(t)=="symbol"?t:t+""}function kt(e,t){if(j(e)!="object"||!e)return e;var n=e[Symbol.toPrimitive];if(n!==void 0){var l=n.call(e,t);if(j(l)!="object")return l;throw new TypeError("@@toPrimitive must return a primitive value.")}return(t==="string"?String:Number)(e)}function St(e){return Ot(e)||Ct(e)||ne(e)||$t()}function $t(){throw new TypeError(`Invalid attempt to spread non-iterable instance.
In order to be iterable, non-array objects must have a [Symbol.iterator]() method.`)}function ne(e,t){if(e){if(typeof e=="string")return q(e,t);var n={}.toString.call(e).slice(8,-1);return n==="Object"&&e.constructor&&(n=e.constructor.name),n==="Map"||n==="Set"?Array.from(e):n==="Arguments"||/^(?:Ui|I)nt(?:8|16|32)(?:Clamped)?Array$/.test(n)?q(e,t):void 0}}function Ct(e){if(typeof Symbol<"u"&&e[Symbol.iterator]!=null||e["@@iterator"]!=null)return Array.from(e)}function Ot(e){if(Array.isArray(e))return q(e)}function q(e,t){(t==null||t>e.length)&&(t=e.length);for(var n=0,l=Array(t);n<t;n++)l[n]=e[n];return l}var le={name:"TreeSelect",extends:vt,inheritAttrs:!1,emits:["before-show","before-hide","change","show","hide","node-select","node-unselect","node-expand","node-collapse","focus","blur","update:expandedKeys"],inject:{$pcFluid:{default:null}},data:function(){return{focused:!1,overlayVisible:!1,d_expandedKeys:this.expandedKeys||{}}},watch:{modelValue:{handler:function(){this.selfChange||this.updateTreeState(),this.selfChange=!1},immediate:!0},options:function(){this.updateTreeState()},expandedKeys:function(t){this.d_expandedKeys=t}},outsideClickListener:null,resizeListener:null,scrollHandler:null,overlay:null,selfChange:!1,selfClick:!1,beforeUnmount:function(){this.unbindOutsideClickListener(),this.unbindResizeListener(),this.scrollHandler&&(this.scrollHandler.destroy(),this.scrollHandler=null),this.overlay&&(z.clear(this.overlay),this.overlay=null)},mounted:function(){this.updateTreeState()},methods:{show:function(){this.$emit("before-show"),this.overlayVisible=!0},hide:function(){this.$emit("before-hide"),this.overlayVisible=!1,this.$refs.focusInput.focus()},onFocus:function(t){this.focused=!0,this.$emit("focus",t)},onBlur:function(t){var n,l;this.focused=!1,this.$emit("blur",t),(n=(l=this.formField).onBlur)===null||n===void 0||n.call(l)},onClick:function(t){this.disabled||t.target.tagName==="INPUT"||t.target.getAttribute("data-pc-section")==="clearicon"||t.target.closest('[data-pc-section="clearicon"]')||(!this.overlay||!this.overlay.contains(t.target))&&(this.overlayVisible?this.hide():this.show(),F(this.$refs.focusInput))},onClearClick:function(){this.onSelectionChange(null)},onSelectionChange:function(t){this.selfChange=!0,this.writeValue(t),this.$emit("change",t)},onNodeSelect:function(t){this.$emit("node-select",t),this.selectionMode==="single"&&this.hide()},onNodeUnselect:function(t){this.$emit("node-unselect",t)},onNodeToggle:function(t){this.d_expandedKeys=t,this.$emit("update:expandedKeys",this.d_expandedKeys)},getSelectedItemsLabel:function(){var t=/{(.*?)}/,n=this.selectedItemsLabel||this.$primevue.config.locale.selectionMessage;return t.test(n)?n.replace(n.match(t)[0],Object.keys(this.d_value).length+""):n},onFirstHiddenFocus:function(t){var n=t.relatedTarget===this.$refs.focusInput?Le(this.overlay,':not([data-p-hidden-focusable="true"])'):this.$refs.focusInput;F(n)},onLastHiddenFocus:function(t){var n=t.relatedTarget===this.$refs.focusInput?Ie(this.overlay,':not([data-p-hidden-focusable="true"])'):this.$refs.focusInput;F(n)},onKeyDown:function(t){switch(t.code){case"ArrowDown":this.onArrowDownKey(t);break;case"Space":case"Enter":case"NumpadEnter":this.onEnterKey(t);break;case"Escape":this.onEscapeKey(t);break;case"Tab":this.onTabKey(t);break}},onArrowDownKey:function(t){var n=this;this.overlayVisible||(this.show(),this.$nextTick(function(){var l=Te(n.$refs.tree.$el,'[data-pc-section="treeitem"]'),c=St(l).find(function(a){return a.getAttribute("tabindex")==="0"});F(c)}),t.preventDefault())},onEnterKey:function(t){this.overlayVisible?this.hide():this.onArrowDownKey(t),t.preventDefault()},onEscapeKey:function(t){this.overlayVisible&&(this.hide(),t.preventDefault())},onTabKey:function(t){var n=arguments.length>1&&arguments[1]!==void 0?arguments[1]:!1;n||this.overlayVisible&&this.hasFocusableElements()&&(F(this.$refs.firstHiddenFocusableElementOnOverlay),t.preventDefault())},hasFocusableElements:function(){return G(this.overlay,':not([data-p-hidden-focusable="true"])').length>0},onOverlayEnter:function(t){z.set("overlay",t,this.$primevue.config.zIndex.overlay),Ee(t,{position:"absolute",top:"0",left:"0"}),this.alignOverlay(),this.focus()},onOverlayAfterEnter:function(){this.bindOutsideClickListener(),this.bindScrollListener(),this.bindResizeListener(),this.scrollValueInView(),this.$emit("show")},onOverlayLeave:function(){this.unbindOutsideClickListener(),this.unbindScrollListener(),this.unbindResizeListener(),this.$emit("hide"),this.overlay=null},onOverlayAfterLeave:function(t){z.clear(t)},focus:function(){var t=G(this.overlay);t&&t.length>0&&t[0].focus()},alignOverlay:function(){this.appendTo==="self"?Ve(this.overlay,this.$el):(this.overlay.style.minWidth=Ke(this.$el)+"px",Fe(this.overlay,this.$el))},bindOutsideClickListener:function(){var t=this;this.outsideClickListener||(this.outsideClickListener=function(n){t.overlayVisible&&!t.selfClick&&t.isOutsideClicked(n)&&t.hide(),t.selfClick=!1},document.addEventListener("click",this.outsideClickListener,!0))},unbindOutsideClickListener:function(){this.outsideClickListener&&(document.removeEventListener("click",this.outsideClickListener,!0),this.outsideClickListener=null)},bindScrollListener:function(){var t=this;this.scrollHandler||(this.scrollHandler=new je(this.$refs.container,function(){t.overlayVisible&&t.hide()})),this.scrollHandler.bindScrollListener()},unbindScrollListener:function(){this.scrollHandler&&this.scrollHandler.unbindScrollListener()},bindResizeListener:function(){var t=this;this.resizeListener||(this.resizeListener=function(){t.overlayVisible&&!Pe()&&t.hide()},window.addEventListener("resize",this.resizeListener))},unbindResizeListener:function(){this.resizeListener&&(window.removeEventListener("resize",this.resizeListener),this.resizeListener=null)},isOutsideClicked:function(t){return!(this.$el.isSameNode(t.target)||this.$el.contains(t.target)||this.overlay&&this.overlay.contains(t.target))},overlayRef:function(t){this.overlay=t},onOverlayClick:function(t){Me.emit("overlay-click",{originalEvent:t,target:this.$el}),this.selfClick=!0},onOverlayKeydown:function(t){t.code==="Escape"&&this.hide()},fillNodeMap:function(t,n){var l,c=this;n[t.key]=t,(l=t.children)!==null&&l!==void 0&&l.length&&t.children.forEach(function(a){return c.fillNodeMap(a,n)})},isSelected:function(t,n){return this.selectionMode==="checkbox"?n[t.key]&&n[t.key].checked:n[t.key]},updateTreeState:function(){var t=ee({},this.d_value);t&&this.options&&this.updateTreeBranchState(null,null,t)},updateTreeBranchState:function(t,n,l){if(t){if(this.isSelected(t,l)&&(this.expandPath(n),delete l[t.key]),Object.keys(l).length&&t.children){var c=_(t.children),a;try{for(c.s();!(a=c.n()).done;){var p=a.value;n.push(t.key),this.updateTreeBranchState(p,n,l)}}catch(K){c.e(K)}finally{c.f()}}}else{var g=_(this.options),w;try{for(g.s();!(w=g.n()).done;){var i=w.value;this.updateTreeBranchState(i,[],l)}}catch(K){g.e(K)}finally{g.f()}}},expandPath:function(t){if(t.length>0){var n=_(t),l;try{for(n.s();!(l=n.n()).done;){var c=l.value;this.d_expandedKeys[c]=!0}}catch(a){n.e(a)}finally{n.f()}this.d_expandedKeys=ee({},this.d_expandedKeys),this.$emit("update:expandedKeys",this.d_expandedKeys)}},scrollValueInView:function(){if(this.overlay){var t=Ne(this.overlay,'[data-p-selected="true"]');t&&t.scrollIntoView({block:"nearest",inline:"start"})}}},computed:{nodeMap:function(){var t,n=this,l={};return(t=this.options)===null||t===void 0||t.forEach(function(c){return n.fillNodeMap(c,l)}),l},selectedNodes:function(){var t=this,n=[];return this.d_value&&this.options&&Object.keys(this.d_value).forEach(function(l){var c=t.nodeMap[l];t.isSelected(c,t.d_value)&&n.push(c)}),n},label:function(){var t=this.selectedNodes,n;return t.length?B(this.maxSelectedLabels)&&t.length>this.maxSelectedLabels?n=this.getSelectedItemsLabel():n=t.map(function(l){return l.label}).join(", "):n=this.placeholder,n},chipSelectedItems:function(){return B(this.maxSelectedLabels)&&this.d_value&&Object.keys(this.d_value).length>this.maxSelectedLabels},emptyMessageText:function(){return this.emptyMessage||this.$primevue.config.locale.emptyMessage},emptyValue:function(){return!this.$filled},emptyOptions:function(){return!this.options||this.options.length===0},listId:function(){return this.$id+"_list"},hasFluid:function(){return Ae(this.fluid)?!!this.$pcFluid:this.fluid},isClearIconVisible:function(){return this.showClear&&this.d_value!=null&&B(this.options)}},components:{TSTree:Xe,Chip:Qe,Portal:De,ChevronDownIcon:Ue,TimesIcon:xe},directives:{ripple:ze}};function P(e){"@babel/helpers - typeof";return P=typeof Symbol=="function"&&typeof Symbol.iterator=="symbol"?function(t){return typeof t}:function(t){return t&&typeof Symbol=="function"&&t.constructor===Symbol&&t!==Symbol.prototype?"symbol":typeof t},P(e)}function te(e,t){var n=Object.keys(e);if(Object.getOwnPropertySymbols){var l=Object.getOwnPropertySymbols(e);t&&(l=l.filter(function(c){return Object.getOwnPropertyDescriptor(e,c).enumerable})),n.push.apply(n,l)}return n}function N(e){for(var t=1;t<arguments.length;t++){var n=arguments[t]!=null?arguments[t]:{};t%2?te(Object(n),!0).forEach(function(l){Lt(e,l,n[l])}):Object.getOwnPropertyDescriptors?Object.defineProperties(e,Object.getOwnPropertyDescriptors(n)):te(Object(n)).forEach(function(l){Object.defineProperty(e,l,Object.getOwnPropertyDescriptor(n,l))})}return e}function Lt(e,t,n){return(t=It(t))in e?Object.defineProperty(e,t,{value:n,enumerable:!0,configurable:!0,writable:!0}):e[t]=n,e}function It(e){var t=Tt(e,"string");return P(t)=="symbol"?t:t+""}function Tt(e,t){if(P(e)!="object"||!e)return e;var n=e[Symbol.toPrimitive];if(n!==void 0){var l=n.call(e,t);if(P(l)!="object")return l;throw new TypeError("@@toPrimitive must return a primitive value.")}return(t==="string"?String:Number)(e)}var Et=["id","disabled","tabindex","aria-labelledby","aria-label","aria-expanded","aria-controls"],Vt={key:0},Kt=["aria-expanded"];function Ft(e,t,n,l,c,a){var p=H("Chip"),g=H("TSTree"),w=H("Portal");return b(),k("div",v({ref:"container",class:e.cx("root"),style:e.sx("root"),onClick:t[10]||(t[10]=function(){return a.onClick&&a.onClick.apply(a,arguments)})},e.ptmi("root")),[m("div",v({class:"p-hidden-accessible"},e.ptm("hiddenInputContainer"),{"data-p-hidden-accessible":!0}),[m("input",v({ref:"focusInput",id:e.inputId,type:"text",role:"combobox",class:e.inputClass,style:e.inputStyle,readonly:"",disabled:e.disabled,tabindex:e.disabled?-1:e.tabindex,"aria-labelledby":e.ariaLabelledby,"aria-label":e.ariaLabel,"aria-haspopup":"tree","aria-expanded":c.overlayVisible,"aria-controls":a.listId,onFocus:t[0]||(t[0]=function(i){return a.onFocus(i)}),onBlur:t[1]||(t[1]=function(i){return a.onBlur(i)}),onKeydown:t[2]||(t[2]=function(i){return a.onKeyDown(i)})},N(N({},e.inputProps),e.ptm("hiddenInput"))),null,16,Et)],16),m("div",v({class:e.cx("labelContainer")},e.ptm("labelContainer")),[m("div",v({class:e.cx("label")},e.ptm("label")),[L(e.$slots,"value",{value:a.selectedNodes,placeholder:e.placeholder},function(){return[e.display==="comma"?(b(),k(T,{key:0},[R($(a.label||"empty"),1)],64)):e.display==="chip"?(b(),k(T,{key:1},[a.chipSelectedItems?(b(),k("span",Vt,$(a.label),1)):(b(),k(T,{key:1},[(b(!0),k(T,null,W(a.selectedNodes,function(i){return b(),k("div",v({key:i.key,class:e.cx("chipItem"),ref_for:!0},e.ptm("chipItem")),[s(p,{class:E(e.cx("pcChip")),label:i.label,unstyled:e.unstyled,pt:e.ptm("pcChip")},null,8,["class","label","unstyled","pt"])],16)}),128)),a.emptyValue?(b(),k(T,{key:0},[R($(e.placeholder||"empty"),1)],64)):V("",!0)],64))],64)):V("",!0)]})],16)],16),a.isClearIconVisible?L(e.$slots,"clearicon",{key:0,class:E(e.cx("clearIcon")),clearCallback:a.onClearClick},function(){return[(b(),A(J(e.clearIcon?"i":"TimesIcon"),v({ref:"clearIcon",class:[e.cx("clearIcon"),e.clearIcon],onClick:a.onClearClick},e.ptm("clearIcon"),{"data-pc-section":"clearicon"}),null,16,["class","onClick"]))]}):V("",!0),m("div",v({class:e.cx("dropdown"),role:"button","aria-haspopup":"tree","aria-expanded":c.overlayVisible},e.ptm("dropdown")),[L(e.$slots,e.$slots.dropdownicon?"dropdownicon":"triggericon",{class:E(e.cx("dropdownIcon"))},function(){return[(b(),A(J("ChevronDownIcon"),v({class:e.cx("dropdownIcon")},e.ptm("dropdownIcon")),null,16,["class"]))]})],16,Kt),s(w,{appendTo:e.appendTo},{default:h(function(){return[s(Be,v({name:"p-connected-overlay",onEnter:a.onOverlayEnter,onAfterEnter:a.onOverlayAfterEnter,onLeave:a.onOverlayLeave,onAfterLeave:a.onOverlayAfterLeave},e.ptm("transition")),{default:h(function(){return[c.overlayVisible?(b(),k("div",v({key:0,ref:a.overlayRef,onClick:t[8]||(t[8]=function(){return a.onOverlayClick&&a.onOverlayClick.apply(a,arguments)}),class:[e.cx("panel"),e.panelClass],onKeydown:t[9]||(t[9]=function(){return a.onOverlayKeydown&&a.onOverlayKeydown.apply(a,arguments)})},N(N({},e.panelProps),e.ptm("panel"))),[m("span",v({ref:"firstHiddenFocusableElementOnOverlay",role:"presentation",class:"p-hidden-accessible p-hidden-focusable",tabindex:0,onFocus:t[3]||(t[3]=function(){return a.onFirstHiddenFocus&&a.onFirstHiddenFocus.apply(a,arguments)})},e.ptm("hiddenFirstFocusableEl"),{"data-p-hidden-accessible":!0,"data-p-hidden-focusable":!0}),null,16),L(e.$slots,"header",{value:e.d_value,options:e.options}),m("div",v({class:e.cx("treeContainer"),style:{"max-height":e.scrollHeight}},e.ptm("treeContainer")),[s(g,{ref:"tree",id:a.listId,value:e.options,selectionMode:e.selectionMode,loading:e.loading,loadingIcon:e.loadingIcon,loadingMode:e.loadingMode,filter:e.filter,filterBy:e.filterBy,filterMode:e.filterMode,filterPlaceholder:e.filterPlaceholder,filterLocale:e.filterLocale,"onUpdate:selectionKeys":a.onSelectionChange,selectionKeys:e.d_value,expandedKeys:c.d_expandedKeys,"onUpdate:expandedKeys":a.onNodeToggle,metaKeySelection:e.metaKeySelection,onNodeExpand:t[4]||(t[4]=function(i){return e.$emit("node-expand",i)}),onNodeCollapse:t[5]||(t[5]=function(i){return e.$emit("node-collapse",i)}),onNodeSelect:a.onNodeSelect,onNodeUnselect:a.onNodeUnselect,onClick:t[6]||(t[6]=He(function(){},["stop"])),level:0,unstyled:e.unstyled,pt:e.ptm("pcTree")},Re({_:2},[e.$slots.option?{name:"default",fn:h(function(i){return[L(e.$slots,"option",{node:i.node,expanded:i.expanded,selected:i.selected})]}),key:"0"}:void 0,e.$slots.itemtoggleicon?{name:"toggleicon",fn:h(function(i){return[L(e.$slots,"itemtoggleicon",{node:i.node,expanded:i.expanded,class:E(i.class)})]}),key:"1"}:e.$slots.itemtogglericon?{name:"togglericon",fn:h(function(i){return[L(e.$slots,"itemtogglericon",{node:i.node,expanded:i.expanded,class:E(i.class)})]}),key:"2"}:void 0,e.$slots.itemcheckboxicon?{name:"checkboxicon",fn:h(function(i){return[L(e.$slots,"itemcheckboxicon",{checked:i.checked,partialChecked:i.partialChecked,class:E(i.class)})]}),key:"3"}:void 0]),1032,["id","value","selectionMode","loading","loadingIcon","loadingMode","filter","filterBy","filterMode","filterPlaceholder","filterLocale","onUpdate:selectionKeys","selectionKeys","expandedKeys","onUpdate:expandedKeys","metaKeySelection","onNodeSelect","onNodeUnselect","unstyled","pt"]),a.emptyOptions&&!e.loading?(b(),k("div",v({key:0,class:e.cx("emptyMessage")},e.ptm("emptyMessage")),[L(e.$slots,"empty",{},function(){return[R($(a.emptyMessageText),1)]})],16)):V("",!0)],16),L(e.$slots,"footer",{value:e.d_value,options:e.options}),m("span",v({ref:"lastHiddenFocusableElementOnOverlay",role:"presentation",class:"p-hidden-accessible p-hidden-focusable",tabindex:0,onFocus:t[7]||(t[7]=function(){return a.onLastHiddenFocus&&a.onLastHiddenFocus.apply(a,arguments)})},e.ptm("hiddenLastFocusableEl"),{"data-p-hidden-accessible":!0,"data-p-hidden-focusable":!0}),null,16)],16)):V("",!0)]}),_:3},16,["onEnter","onAfterEnter","onLeave","onAfterLeave"])]}),_:3},8,["appendTo"])],16)}le.render=Ft;const jt={class:"users-page p-4"},Pt={class:"flex justify-between items-center mb-3"},Mt={class:"text-xl font-semibold"},Nt={class:"flex gap-2"},At={class:"flex items-center gap-2"},Dt={class:"font-medium"},Ut={class:"text-sm text-color-secondary"},xt={class:"flex gap-1 flex-wrap"},zt={class:"grid formgrid p-fluid"},Bt={class:"field col-12"},Ht={class:"field col-12"},Rt={class:"field col-12"},_t={class:"flex flex-col gap-2"},Wt=["for"],qt={__name:"Users",setup(e){const t=qe();Ye();const n=S(!1),l=S({search:""}),c=S([]),a=S(!1),p=S(null),g=S(null),w=S(!1),i=S([]),K=S(["Engineering","Marketing","Finance","HR","Design"]),D=S([]),U=S([]),ae=S([]);Ze(async()=>{await Promise.all([x(),re(),ie()])});async function x(){w.value=!0;try{const f=await dt();i.value=f.data||[]}catch(f){console.error("Failed to load users:",f),i.value=[]}finally{w.value=!1}}async function re(){try{const o=(await ct()).data||[];D.value=o.map(u=>({key:u.key||u.name||u,label:u.label||u.name||u}))}catch(f){console.error("Failed to load roles:",f),D.value=[{key:"admin",label:r("admin.roleAdmin")},{key:"editor",label:r("admin.roleEditor")},{key:"viewer",label:r("admin.roleViewer")}]}}async function ie(){try{const o=(await ut()).data||[];U.value=Array.isArray(o)&&o.length?[{key:"0",label:r("admin.allData"),children:o.map((u,C)=>({key:`0-${C}`,label:u.label||u.name||u}))}]:[{key:"0",label:r("admin.allData"),children:[{key:"0-0",label:r("admin.departmentSales")},{key:"0-1",label:r("admin.departmentMarketing")},{key:"0-2",label:r("admin.departmentFinance")},{key:"0-3",label:r("admin.departmentEngineering")}]}]}catch(f){console.error("Failed to load permissions:",f),U.value=[{key:"0",label:r("admin.allData"),children:[{key:"0-0",label:r("admin.departmentSales")},{key:"0-1",label:r("admin.departmentMarketing")},{key:"0-2",label:r("admin.departmentFinance")},{key:"0-3",label:r("admin.departmentEngineering")}]}]}}function se(){p.value={name:"",email:"",department:null,roles:[],status:!0},g.value=null,a.value=!0}function oe(f){p.value={...f},g.value=null,a.value=!0}async function de(){var f,o;try{await pt({}),t.add({severity:"success",summary:r("admin.imported"),detail:r("admin.usersImported"),life:3e3}),await x()}catch(u){console.error("Failed to import users:",u),t.add({severity:"error",summary:r("admin.failed"),detail:((o=(f=u==null?void 0:u.response)==null?void 0:f.data)==null?void 0:o.message)||r("admin.importFailedMsg"),life:3e3})}}async function ce(){var f,o;if(p.value){n.value=!0;try{p.value.id?(await Q(p.value.id,p.value),t.add({severity:"success",summary:r("admin.updated"),detail:r("admin.userUpdated",{name:p.value.name}),life:3e3})):(await ft(p.value),t.add({severity:"success",summary:r("admin.created"),detail:r("admin.userCreated",{name:p.value.name}),life:3e3})),a.value=!1,await x()}catch(u){console.error("Failed to save user:",u),t.add({severity:"error",summary:r("admin.failed"),detail:((o=(f=u==null?void 0:u.response)==null?void 0:f.data)==null?void 0:o.message)||r("admin.saveUserFailed"),life:3e3})}finally{n.value=!1}}}async function ue(f){var o,u;try{f.id&&await Q(f.id,{status:f.status}),t.add({severity:"success",summary:r("admin.updated"),detail:r("admin.statusChanged",{name:f.name}),life:3e3})}catch(C){console.error("Failed to update user status:",C),f.status=!f.status,t.add({severity:"error",summary:r("admin.failed"),detail:((u=(o=C==null?void 0:C.response)==null?void 0:o.data)==null?void 0:u.message)||r("admin.statusUpdateFailed"),life:3e3})}}return(f,o)=>{var Z;const u=Ge,C=Je,pe=ot,O=at,fe=st,me=it,ye=rt,Y=lt,he=nt,M=tt,be=et,ve=le,ge=Ce,we=$e,ke=Se;return b(),k("div",jt,[m("div",Pt,[m("span",Mt,$(y(r)("admin.userManagement")),1)]),s(pe,{class:"mb-3"},{start:h(()=>[m("div",Nt,[s(u,{label:y(r)("admin.newUser"),icon:"pi pi-plus",severity:"primary",onClick:se},null,8,["label"]),s(u,{label:y(r)("admin.batchImport"),icon:"pi pi-upload",severity:"secondary",onClick:de},null,8,["label"])])]),end:h(()=>[s(C,{modelValue:l.value.search,"onUpdate:modelValue":o[0]||(o[0]=d=>l.value.search=d),placeholder:y(r)("admin.searchUsers"),class:"w-80"},null,8,["modelValue","placeholder"])]),_:1}),s(Y,{value:i.value,selection:c.value,"onUpdate:selection":o[1]||(o[1]=d=>c.value=d),dataKey:"id",stripedRows:"",paginator:!0,rows:10,rowsPerPageOptions:[10,20,50],class:"p-datatable-sm"},{default:h(()=>[s(O,{selectionMode:"multiple",headerStyle:"width: 3rem"}),s(O,{field:"name",header:y(r)("admin.user")},{body:h(({data:d})=>[m("div",At,[s(fe,{image:d.avatar,shape:"circle",size:"normal"},null,8,["image"]),m("div",null,[m("div",Dt,$(d.name),1),m("div",Ut,$(d.email),1)])])]),_:1},8,["header"]),s(O,{field:"department",header:y(r)("admin.department")},null,8,["header"]),s(O,{field:"roles",header:y(r)("admin.roles")},{body:h(({data:d})=>[m("div",xt,[(b(!0),k(T,null,W(d.roles,I=>(b(),A(me,{key:I,value:I,severity:I==="Admin"?"danger":"info"},null,8,["value","severity"]))),128))])]),_:1},8,["header"]),s(O,{header:y(r)("admin.status")},{body:h(({data:d})=>[s(ye,{modelValue:d.status,"onUpdate:modelValue":I=>d.status=I,onChange:I=>ue(d)},null,8,["modelValue","onUpdate:modelValue","onChange"])]),_:1},8,["header"]),s(O,{field:"lastLogin",header:y(r)("admin.lastLogin")},null,8,["header"]),s(O,{header:y(r)("admin.actions"),headerStyle:"width: 8rem"},{body:h(({data:d})=>[s(u,{icon:"pi pi-ellipsis-v",text:"",rounded:"",onClick:I=>oe(d)},null,8,["onClick"])]),_:1},8,["header"])]),_:1},8,["value","selection"]),s(we,{visible:a.value,"onUpdate:visible":o[8]||(o[8]=d=>a.value=d),header:(Z=p.value)==null?void 0:Z.name,modal:"",style:{width:"50rem"},closable:!0},{footer:h(()=>[s(u,{label:y(r)("admin.cancel"),severity:"secondary",text:"",onClick:o[7]||(o[7]=d=>a.value=!1)},null,8,["label"]),s(u,{label:y(r)("admin.save"),severity:"primary",loading:n.value,onClick:ce},null,8,["label","loading"])]),default:h(()=>[p.value?(b(),A(ge,{key:0},{default:h(()=>[s(M,{header:y(r)("admin.tabBasicInfo")},{default:h(()=>[m("div",zt,[m("div",Bt,[m("label",null,$(y(r)("admin.name")),1),s(C,{modelValue:p.value.name,"onUpdate:modelValue":o[2]||(o[2]=d=>p.value.name=d)},null,8,["modelValue"])]),m("div",Ht,[m("label",null,$(y(r)("admin.email")),1),s(C,{modelValue:p.value.email,"onUpdate:modelValue":o[3]||(o[3]=d=>p.value.email=d)},null,8,["modelValue"])]),m("div",Rt,[m("label",null,$(y(r)("admin.department")),1),s(he,{modelValue:p.value.department,"onUpdate:modelValue":o[4]||(o[4]=d=>p.value.department=d),options:K.value,class:"w-full"},null,8,["modelValue","options"])])])]),_:1},8,["header"]),s(M,{header:y(r)("admin.tabRoleAssignment")},{default:h(()=>[m("div",_t,[(b(!0),k(T,null,W(D.value,d=>(b(),k("div",{key:d.key,class:"flex items-center gap-2"},[s(be,{id:d.key,binary:!0,modelValue:p.value.roles,"onUpdate:modelValue":o[5]||(o[5]=I=>p.value.roles=I),value:d.label},null,8,["id","modelValue","value"]),m("label",{for:d.key},$(d.label),9,Wt)]))),128))])]),_:1},8,["header"]),s(M,{header:y(r)("admin.tabDataPermissions")},{default:h(()=>[s(ve,{modelValue:g.value,"onUpdate:modelValue":o[6]||(o[6]=d=>g.value=d),options:U.value,selectionMode:"checkbox",class:"w-full"},null,8,["modelValue","options"])]),_:1},8,["header"]),s(M,{header:y(r)("admin.tabOperationLogs")},{default:h(()=>[s(Y,{value:ae.value,stripedRows:"",class:"p-datatable-sm"},{default:h(()=>[s(O,{field:"time",header:y(r)("admin.time")},null,8,["header"]),s(O,{field:"action",header:y(r)("admin.action")},null,8,["header"]),s(O,{field:"ip",header:y(r)("admin.ip")},null,8,["header"])]),_:1},8,["value"])]),_:1},8,["header"])]),_:1})):V("",!0)]),_:1},8,["visible","header"]),s(ke)])}}},hn=We(qt,[["__scopeId","data-v-defb6a57"]]);export{hn as default};
