import{B as xe,au as $e,av as ze,h as g,b as y,d as n,M as Ce,C as p,ar as Te,aw as Ve,ax as Se,_ as Le,m as Pe,S as Ee,r as b,t as o,c as je,o as Fe,f as a,w as x,e as f,u as d,n as X,F as Z,g as de,q as ee,H as Oe,y as Me,s as He,N as Re,T as Ue,E as qe,j as De,v as Ae,k as Ne}from"./index-MA1MvVZp.js";import{s as Be}from"./index-Dk5_plaa.js";import{s as Ie}from"./index-Vyakg_wR.js";import{s as _e}from"./index-ouYdON9D.js";import{s as Qe}from"./index-CXdXt5mm.js";import{s as Je}from"./index-DzbT8TMN.js";import{s as ce}from"./index-CEaMW9WL.js";import{a as Ke,u as Ge,c as We,e as Ye}from"./reports-9vBraWZk.js";import{r as le}from"./request-D8WD4phZ.js";import"./index-evyQ18pi.js";import"./index-C_kBXH6m.js";var Xe=({dt:e})=>`
/*!
* Quill Editor v1.3.3
* https://quilljs.com/
* Copyright (c) 2014, Jason Chen
* Copyright (c) 2013, salesforce.com
*/
.ql-container {
    box-sizing: border-box;
    font-family: Helvetica, Arial, sans-serif;
    font-size: 13px;
    height: 100%;
    margin: 0;
    position: relative;
}
.ql-container.ql-disabled .ql-tooltip {
    visibility: hidden;
}
.ql-container.ql-disabled .ql-editor ul[data-checked] > li::before {
    pointer-events: none;
}
.ql-clipboard {
    inset-inline-start: -100000px;
    height: 1px;
    overflow-y: hidden;
    position: absolute;
    top: 50%;
}
.ql-clipboard p {
    margin: 0;
    padding: 0;
}
.ql-editor {
    box-sizing: border-box;
    line-height: 1.42;
    height: 100%;
    outline: none;
    overflow-y: auto;
    padding: 12px 15px;
    tab-size: 4;
    -moz-tab-size: 4;
    text-align: left;
    white-space: pre-wrap;
    word-wrap: break-word;
}
.ql-editor > * {
    cursor: text;
}
.ql-editor p,
.ql-editor ol,
.ql-editor ul,
.ql-editor pre,
.ql-editor blockquote,
.ql-editor h1,
.ql-editor h2,
.ql-editor h3,
.ql-editor h4,
.ql-editor h5,
.ql-editor h6 {
    margin: 0;
    padding: 0;
    counter-reset: list-1 list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9;
}
.ql-editor ol,
.ql-editor ul {
    padding-inline-start: 1.5rem;
}
.ql-editor ol > li,
.ql-editor ul > li {
    list-style-type: none;
}
.ql-editor ul > li::before {
    content: '\\2022';
}
.ql-editor ul[data-checked='true'],
.ql-editor ul[data-checked='false'] {
    pointer-events: none;
}
.ql-editor ul[data-checked='true'] > li *,
.ql-editor ul[data-checked='false'] > li * {
    pointer-events: all;
}
.ql-editor ul[data-checked='true'] > li::before,
.ql-editor ul[data-checked='false'] > li::before {
    color: #777;
    cursor: pointer;
    pointer-events: all;
}
.ql-editor ul[data-checked='true'] > li::before {
    content: '\\2611';
}
.ql-editor ul[data-checked='false'] > li::before {
    content: '\\2610';
}
.ql-editor li::before {
    display: inline-block;
    white-space: nowrap;
    width: 1.2rem;
}
.ql-editor li:not(.ql-direction-rtl)::before {
    margin-inline-start: -1.5rem;
    margin-inline-end: 0.3rem;
    text-align: right;
}
.ql-editor li.ql-direction-rtl::before {
    margin-inline-start: 0.3rem;
    margin-inline-end: -1.5rem;
}
.ql-editor ol li:not(.ql-direction-rtl),
.ql-editor ul li:not(.ql-direction-rtl) {
    padding-inline-start: 1.5rem;
}
.ql-editor ol li.ql-direction-rtl,
.ql-editor ul li.ql-direction-rtl {
    padding-inline-end: 1.5rem;
}
.ql-editor ol li {
    counter-reset: list-1 list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9;
    counter-increment: list-0;
}
.ql-editor ol li:before {
    content: counter(list-0, decimal) '. ';
}
.ql-editor ol li.ql-indent-1 {
    counter-increment: list-1;
}
.ql-editor ol li.ql-indent-1:before {
    content: counter(list-1, lower-alpha) '. ';
}
.ql-editor ol li.ql-indent-1 {
    counter-reset: list-2 list-3 list-4 list-5 list-6 list-7 list-8 list-9;
}
.ql-editor ol li.ql-indent-2 {
    counter-increment: list-2;
}
.ql-editor ol li.ql-indent-2:before {
    content: counter(list-2, lower-roman) '. ';
}
.ql-editor ol li.ql-indent-2 {
    counter-reset: list-3 list-4 list-5 list-6 list-7 list-8 list-9;
}
.ql-editor ol li.ql-indent-3 {
    counter-increment: list-3;
}
.ql-editor ol li.ql-indent-3:before {
    content: counter(list-3, decimal) '. ';
}
.ql-editor ol li.ql-indent-3 {
    counter-reset: list-4 list-5 list-6 list-7 list-8 list-9;
}
.ql-editor ol li.ql-indent-4 {
    counter-increment: list-4;
}
.ql-editor ol li.ql-indent-4:before {
    content: counter(list-4, lower-alpha) '. ';
}
.ql-editor ol li.ql-indent-4 {
    counter-reset: list-5 list-6 list-7 list-8 list-9;
}
.ql-editor ol li.ql-indent-5 {
    counter-increment: list-5;
}
.ql-editor ol li.ql-indent-5:before {
    content: counter(list-5, lower-roman) '. ';
}
.ql-editor ol li.ql-indent-5 {
    counter-reset: list-6 list-7 list-8 list-9;
}
.ql-editor ol li.ql-indent-6 {
    counter-increment: list-6;
}
.ql-editor ol li.ql-indent-6:before {
    content: counter(list-6, decimal) '. ';
}
.ql-editor ol li.ql-indent-6 {
    counter-reset: list-7 list-8 list-9;
}
.ql-editor ol li.ql-indent-7 {
    counter-increment: list-7;
}
.ql-editor ol li.ql-indent-7:before {
    content: counter(list-7, lower-alpha) '. ';
}
.ql-editor ol li.ql-indent-7 {
    counter-reset: list-8 list-9;
}
.ql-editor ol li.ql-indent-8 {
    counter-increment: list-8;
}
.ql-editor ol li.ql-indent-8:before {
    content: counter(list-8, lower-roman) '. ';
}
.ql-editor ol li.ql-indent-8 {
    counter-reset: list-9;
}
.ql-editor ol li.ql-indent-9 {
    counter-increment: list-9;
}
.ql-editor ol li.ql-indent-9:before {
    content: counter(list-9, decimal) '. ';
}
.ql-editor .ql-video {
    display: block;
    max-width: 100%;
}
.ql-editor .ql-video.ql-align-center {
    margin: 0 auto;
}
.ql-editor .ql-video.ql-align-right {
    margin: 0 0 0 auto;
}
.ql-editor .ql-bg-black {
    background: #000;
}
.ql-editor .ql-bg-red {
    background: #e60000;
}
.ql-editor .ql-bg-orange {
    background: #f90;
}
.ql-editor .ql-bg-yellow {
    background: #ff0;
}
.ql-editor .ql-bg-green {
    background: #008a00;
}
.ql-editor .ql-bg-blue {
    background: #06c;
}
.ql-editor .ql-bg-purple {
    background: #93f;
}
.ql-editor .ql-color-white {
    color: #fff;
}
.ql-editor .ql-color-red {
    color: #e60000;
}
.ql-editor .ql-color-orange {
    color: #f90;
}
.ql-editor .ql-color-yellow {
    color: #ff0;
}
.ql-editor .ql-color-green {
    color: #008a00;
}
.ql-editor .ql-color-blue {
    color: #06c;
}
.ql-editor .ql-color-purple {
    color: #93f;
}
.ql-editor .ql-font-serif {
    font-family: Georgia, Times New Roman, serif;
}
.ql-editor .ql-font-monospace {
    font-family: Monaco, Courier New, monospace;
}
.ql-editor .ql-size-small {
    font-size: 0.75rem;
}
.ql-editor .ql-size-large {
    font-size: 1.5rem;
}
.ql-editor .ql-size-huge {
    font-size: 2.5rem;
}
.ql-editor .ql-direction-rtl {
    direction: rtl;
    text-align: inherit;
}
.ql-editor .ql-align-center {
    text-align: center;
}
.ql-editor .ql-align-justify {
    text-align: justify;
}
.ql-editor .ql-align-right {
    text-align: right;
}
.ql-editor.ql-blank::before {
    color: rgba(0, 0, 0, 0.6);
    content: attr(data-placeholder);
    font-style: italic;
    inset-inline-start: 15px;
    pointer-events: none;
    position: absolute;
    inset-inline-end: 15px;
}
.ql-snow.ql-toolbar:after,
.ql-snow .ql-toolbar:after {
    clear: both;
    content: '';
    display: table;
}
.ql-snow.ql-toolbar button,
.ql-snow .ql-toolbar button {
    background: none;
    border: none;
    cursor: pointer;
    display: inline-block;
    float: left;
    height: 24px;
    padding-block: 3px;
    padding-inline: 5px;
    width: 28px;
}
.ql-snow.ql-toolbar button svg,
.ql-snow .ql-toolbar button svg {
    float: left;
    height: 100%;
}
.ql-snow.ql-toolbar button:active:hover,
.ql-snow .ql-toolbar button:active:hover {
    outline: none;
}
.ql-snow.ql-toolbar input.ql-image[type='file'],
.ql-snow .ql-toolbar input.ql-image[type='file'] {
    display: none;
}
.ql-snow.ql-toolbar button:hover,
.ql-snow .ql-toolbar button:hover,
.ql-snow.ql-toolbar button:focus,
.ql-snow .ql-toolbar button:focus,
.ql-snow.ql-toolbar button.ql-active,
.ql-snow .ql-toolbar button.ql-active,
.ql-snow.ql-toolbar .ql-picker-label:hover,
.ql-snow .ql-toolbar .ql-picker-label:hover,
.ql-snow.ql-toolbar .ql-picker-label.ql-active,
.ql-snow .ql-toolbar .ql-picker-label.ql-active,
.ql-snow.ql-toolbar .ql-picker-item:hover,
.ql-snow .ql-toolbar .ql-picker-item:hover,
.ql-snow.ql-toolbar .ql-picker-item.ql-selected,
.ql-snow .ql-toolbar .ql-picker-item.ql-selected {
    color: #06c;
}
.ql-snow.ql-toolbar button:hover .ql-fill,
.ql-snow .ql-toolbar button:hover .ql-fill,
.ql-snow.ql-toolbar button:focus .ql-fill,
.ql-snow .ql-toolbar button:focus .ql-fill,
.ql-snow.ql-toolbar button.ql-active .ql-fill,
.ql-snow .ql-toolbar button.ql-active .ql-fill,
.ql-snow.ql-toolbar .ql-picker-label:hover .ql-fill,
.ql-snow .ql-toolbar .ql-picker-label:hover .ql-fill,
.ql-snow.ql-toolbar .ql-picker-label.ql-active .ql-fill,
.ql-snow .ql-toolbar .ql-picker-label.ql-active .ql-fill,
.ql-snow.ql-toolbar .ql-picker-item:hover .ql-fill,
.ql-snow .ql-toolbar .ql-picker-item:hover .ql-fill,
.ql-snow.ql-toolbar .ql-picker-item.ql-selected .ql-fill,
.ql-snow .ql-toolbar .ql-picker-item.ql-selected .ql-fill,
.ql-snow.ql-toolbar button:hover .ql-stroke.ql-fill,
.ql-snow .ql-toolbar button:hover .ql-stroke.ql-fill,
.ql-snow.ql-toolbar button:focus .ql-stroke.ql-fill,
.ql-snow .ql-toolbar button:focus .ql-stroke.ql-fill,
.ql-snow.ql-toolbar button.ql-active .ql-stroke.ql-fill,
.ql-snow .ql-toolbar button.ql-active .ql-stroke.ql-fill,
.ql-snow.ql-toolbar .ql-picker-label:hover .ql-stroke.ql-fill,
.ql-snow .ql-toolbar .ql-picker-label:hover .ql-stroke.ql-fill,
.ql-snow.ql-toolbar .ql-picker-label.ql-active .ql-stroke.ql-fill,
.ql-snow .ql-toolbar .ql-picker-label.ql-active .ql-stroke.ql-fill,
.ql-snow.ql-toolbar .ql-picker-item:hover .ql-stroke.ql-fill,
.ql-snow .ql-toolbar .ql-picker-item:hover .ql-stroke.ql-fill,
.ql-snow.ql-toolbar .ql-picker-item.ql-selected .ql-stroke.ql-fill,
.ql-snow .ql-toolbar .ql-picker-item.ql-selected .ql-stroke.ql-fill {
    fill: #06c;
}
.ql-snow.ql-toolbar button:hover .ql-stroke,
.ql-snow .ql-toolbar button:hover .ql-stroke,
.ql-snow.ql-toolbar button:focus .ql-stroke,
.ql-snow .ql-toolbar button:focus .ql-stroke,
.ql-snow.ql-toolbar button.ql-active .ql-stroke,
.ql-snow .ql-toolbar button.ql-active .ql-stroke,
.ql-snow.ql-toolbar .ql-picker-label:hover .ql-stroke,
.ql-snow .ql-toolbar .ql-picker-label:hover .ql-stroke,
.ql-snow.ql-toolbar .ql-picker-label.ql-active .ql-stroke,
.ql-snow .ql-toolbar .ql-picker-label.ql-active .ql-stroke,
.ql-snow.ql-toolbar .ql-picker-item:hover .ql-stroke,
.ql-snow .ql-toolbar .ql-picker-item:hover .ql-stroke,
.ql-snow.ql-toolbar .ql-picker-item.ql-selected .ql-stroke,
.ql-snow .ql-toolbar .ql-picker-item.ql-selected .ql-stroke,
.ql-snow.ql-toolbar button:hover .ql-stroke-miter,
.ql-snow .ql-toolbar button:hover .ql-stroke-miter,
.ql-snow.ql-toolbar button:focus .ql-stroke-miter,
.ql-snow .ql-toolbar button:focus .ql-stroke-miter,
.ql-snow.ql-toolbar button.ql-active .ql-stroke-miter,
.ql-snow.ql-toolbar button.ql-active .ql-stroke-miter,
.ql-snow.ql-toolbar .ql-picker-label:hover .ql-stroke-miter,
.ql-snow .ql-toolbar .ql-picker-label:hover .ql-stroke-miter,
.ql-snow.ql-toolbar .ql-picker-label.ql-active .ql-stroke-miter,
.ql-snow .ql-toolbar .ql-picker-label.ql-active .ql-stroke-miter,
.ql-snow.ql-toolbar .ql-picker-item:hover .ql-stroke-miter,
.ql-snow .ql-toolbar .ql-picker-item:hover .ql-stroke-miter,
.ql-snow.ql-toolbar .ql-picker-item.ql-selected .ql-stroke-miter,
.ql-snow .ql-toolbar .ql-picker-item.ql-selected .ql-stroke-miter {
    stroke: #06c;
}
@media (pointer: coarse) {
    .ql-snow.ql-toolbar button:hover:not(.ql-active),
    .ql-snow .ql-toolbar button:hover:not(.ql-active) {
        color: #444;
    }
    .ql-snow.ql-toolbar button:hover:not(.ql-active) .ql-fill,
    .ql-snow .ql-toolbar button:hover:not(.ql-active) .ql-fill,
    .ql-snow.ql-toolbar button:hover:not(.ql-active) .ql-stroke.ql-fill,
    .ql-snow .ql-toolbar button:hover:not(.ql-active) .ql-stroke.ql-fill {
        fill: #444;
    }
    .ql-snow.ql-toolbar button:hover:not(.ql-active) .ql-stroke,
    .ql-snow .ql-toolbar button:hover:not(.ql-active) .ql-stroke,
    .ql-snow.ql-toolbar button:hover:not(.ql-active) .ql-stroke-miter,
    .ql-snow .ql-toolbar button:hover:not(.ql-active) .ql-stroke-miter {
        stroke: #444;
    }
}
.ql-snow {
    box-sizing: border-box;
}
.ql-snow * {
    box-sizing: border-box;
}
.ql-snow .ql-hidden {
    display: none;
}
.ql-snow .ql-out-bottom,
.ql-snow .ql-out-top {
    visibility: hidden;
}
.ql-snow .ql-tooltip {
    position: absolute;
    transform: translateY(10px);
}
.ql-snow .ql-tooltip a {
    cursor: pointer;
    text-decoration: none;
}
.ql-snow .ql-tooltip.ql-flip {
    transform: translateY(-10px);
}
.ql-snow .ql-formats {
    display: inline-block;
    vertical-align: middle;
}
.ql-snow .ql-formats:after {
    clear: both;
    content: '';
    display: table;
}
.ql-snow .ql-stroke {
    fill: none;
    stroke: #444;
    stroke-linecap: round;
    stroke-linejoin: round;
    stroke-width: 2;
}
.ql-snow .ql-stroke-miter {
    fill: none;
    stroke: #444;
    stroke-miterlimit: 10;
    stroke-width: 2;
}
.ql-snow .ql-fill,
.ql-snow .ql-stroke.ql-fill {
    fill: #444;
}
.ql-snow .ql-empty {
    fill: none;
}
.ql-snow .ql-even {
    fill-rule: evenodd;
}
.ql-snow .ql-thin,
.ql-snow .ql-stroke.ql-thin {
    stroke-width: 1;
}
.ql-snow .ql-transparent {
    opacity: 0.4;
}
.ql-snow .ql-direction svg:last-child {
    display: none;
}
.ql-snow .ql-direction.ql-active svg:last-child {
    display: inline;
}
.ql-snow .ql-direction.ql-active svg:first-child {
    display: none;
}
.ql-snow .ql-editor h1 {
    font-size: 2rem;
}
.ql-snow .ql-editor h2 {
    font-size: 1.5rem;
}
.ql-snow .ql-editor h3 {
    font-size: 1.17rem;
}
.ql-snow .ql-editor h4 {
    font-size: 1rem;
}
.ql-snow .ql-editor h5 {
    font-size: 0.83rem;
}
.ql-snow .ql-editor h6 {
    font-size: 0.67rem;
}
.ql-snow .ql-editor a {
    text-decoration: underline;
}
.ql-snow .ql-editor blockquote {
    border-inline-start: 4px solid #ccc;
    margin-block-end: 5px;
    margin-block-start: 5px;
    padding-inline-start: 16px;
}
.ql-snow .ql-editor code,
.ql-snow .ql-editor pre {
    background: #f0f0f0;
    border-radius: 3px;
}
.ql-snow .ql-editor pre {
    white-space: pre-wrap;
    margin-block-end: 5px;
    margin-block-start: 5px;
    padding: 5px 10px;
}
.ql-snow .ql-editor code {
    font-size: 85%;
    padding: 2px 4px;
}
.ql-snow .ql-editor pre.ql-syntax {
    background: #23241f;
    color: #f8f8f2;
    overflow: visible;
}
.ql-snow .ql-editor img {
    max-width: 100%;
}
.ql-snow .ql-picker {
    color: #444;
    display: inline-block;
    float: left;
    inset-inline-start: 0;
    font-size: 14px;
    font-weight: 500;
    height: 24px;
    position: relative;
    vertical-align: middle;
}
.ql-snow .ql-picker-label {
    cursor: pointer;
    display: inline-block;
    height: 100%;
    padding-inline-start: 8px;
    padding-inline-end: 2px;
    position: relative;
    width: 100%;
}
.ql-snow .ql-picker-label::before {
    display: inline-block;
    line-height: 22px;
}
.ql-snow .ql-picker-options {
    background: #fff;
    display: none;
    min-width: 100%;
    padding: 4px 8px;
    position: absolute;
    white-space: nowrap;
}
.ql-snow .ql-picker-options .ql-picker-item {
    cursor: pointer;
    display: block;
    padding-block-end: 5px;
    padding-block-start: 5px;
}
.ql-snow .ql-picker.ql-expanded .ql-picker-label {
    color: #ccc;
    z-index: 2;
}
.ql-snow .ql-picker.ql-expanded .ql-picker-label .ql-fill {
    fill: #ccc;
}
.ql-snow .ql-picker.ql-expanded .ql-picker-label .ql-stroke {
    stroke: #ccc;
}
.ql-snow .ql-picker.ql-expanded .ql-picker-options {
    display: block;
    margin-block-start: -1px;
    top: 100%;
    z-index: 1;
}
.ql-snow .ql-color-picker,
.ql-snow .ql-icon-picker {
    width: 28px;
}
.ql-snow .ql-color-picker .ql-picker-label,
.ql-snow .ql-icon-picker .ql-picker-label {
    padding: 2px 4px;
}
.ql-snow .ql-color-picker .ql-picker-label svg,
.ql-snow .ql-icon-picker .ql-picker-label svg {
    inset-inline-end: 4px;
}
.ql-snow .ql-icon-picker .ql-picker-options {
    padding: 4px 0;
}
.ql-snow .ql-icon-picker .ql-picker-item {
    height: 24px;
    width: 24px;
    padding: 2px 4px;
}
.ql-snow .ql-color-picker .ql-picker-options {
    padding: 3px 5px;
    width: 152px;
}
.ql-snow .ql-color-picker .ql-picker-item {
    border: 1px solid transparent;
    float: left;
    height: 16px;
    margin: 2px;
    padding: 0;
    width: 16px;
}
.ql-snow .ql-picker:not(.ql-color-picker):not(.ql-icon-picker) svg {
    position: absolute;
    margin-block-start: -9px;
    inset-inline-end: 0;
    top: 50%;
    width: 18px;
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-label]:not([data-label=''])::before,
.ql-snow .ql-picker.ql-font .ql-picker-label[data-label]:not([data-label=''])::before,
.ql-snow .ql-picker.ql-size .ql-picker-label[data-label]:not([data-label=''])::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-label]:not([data-label=''])::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-label]:not([data-label=''])::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-label]:not([data-label=''])::before {
    content: attr(data-label);
}
.ql-snow .ql-picker.ql-header {
    width: 98px;
}
.ql-snow .ql-picker.ql-header .ql-picker-label::before,
.ql-snow .ql-picker.ql-header .ql-picker-item::before {
    content: 'Normal';
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value='1']::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='1']::before {
    content: 'Heading 1';
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value='2']::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='2']::before {
    content: 'Heading 2';
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value='3']::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='3']::before {
    content: 'Heading 3';
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value='4']::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='4']::before {
    content: 'Heading 4';
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value='5']::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='5']::before {
    content: 'Heading 5';
}
.ql-snow .ql-picker.ql-header .ql-picker-label[data-value='6']::before,
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='6']::before {
    content: 'Heading 6';
}
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='1']::before {
    font-size: 2rem;
}
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='2']::before {
    font-size: 1.5rem;
}
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='3']::before {
    font-size: 1.17rem;
}
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='4']::before {
    font-size: 1rem;
}
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='5']::before {
    font-size: 0.83rem;
}
.ql-snow .ql-picker.ql-header .ql-picker-item[data-value='6']::before {
    font-size: 0.67rem;
}
.ql-snow .ql-picker.ql-font {
    width: 108px;
}
.ql-snow .ql-picker.ql-font .ql-picker-label::before,
.ql-snow .ql-picker.ql-font .ql-picker-item::before {
    content: 'Sans Serif';
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value='serif']::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value='serif']::before {
    content: 'Serif';
}
.ql-snow .ql-picker.ql-font .ql-picker-label[data-value='monospace']::before,
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value='monospace']::before {
    content: 'Monospace';
}
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value='serif']::before {
    font-family: Georgia, Times New Roman, serif;
}
.ql-snow .ql-picker.ql-font .ql-picker-item[data-value='monospace']::before {
    font-family: Monaco, Courier New, monospace;
}
.ql-snow .ql-picker.ql-size {
    width: 98px;
}
.ql-snow .ql-picker.ql-size .ql-picker-label::before,
.ql-snow .ql-picker.ql-size .ql-picker-item::before {
    content: 'Normal';
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value='small']::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='small']::before {
    content: 'Small';
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value='large']::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='large']::before {
    content: 'Large';
}
.ql-snow .ql-picker.ql-size .ql-picker-label[data-value='huge']::before,
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='huge']::before {
    content: 'Huge';
}
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='small']::before {
    font-size: 10px;
}
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='large']::before {
    font-size: 18px;
}
.ql-snow .ql-picker.ql-size .ql-picker-item[data-value='huge']::before {
    font-size: 32px;
}
.ql-snow .ql-color-picker.ql-background .ql-picker-item {
    background: #fff;
}
.ql-snow .ql-color-picker.ql-color .ql-picker-item {
    background: #000;
}
.ql-toolbar.ql-snow {
    border: 1px solid #ccc;
    box-sizing: border-box;
    font-family: 'Helvetica Neue', 'Helvetica', 'Arial', sans-serif;
    padding: 8px;
}
.ql-toolbar.ql-snow .ql-formats {
    margin-inline-end: 15px;
}
.ql-toolbar.ql-snow .ql-picker-label {
    border: 1px solid transparent;
}
.ql-toolbar.ql-snow .ql-picker-options {
    border: 1px solid transparent;
    box-shadow: rgba(0, 0, 0, 0.2) 0 2px 8px;
}
.ql-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-label {
    border-color: #ccc;
}
.ql-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-options {
    border-color: #ccc;
}
.ql-toolbar.ql-snow .ql-color-picker .ql-picker-item.ql-selected,
.ql-toolbar.ql-snow .ql-color-picker .ql-picker-item:hover {
    border-color: #000;
}
.ql-toolbar.ql-snow + .ql-container.ql-snow {
    border-block-start: 0;
}
.ql-snow .ql-tooltip {
    background: #fff;
    border: 1px solid #ccc;
    box-shadow: 0 0 5px #ddd;
    color: #444;
    padding: 5px 12px;
    white-space: nowrap;
}
.ql-snow .ql-tooltip::before {
    content: 'Visit URL:';
    line-height: 26px;
    margin-inline-end: 8px;
}
.ql-snow .ql-tooltip input[type='text'] {
    display: none;
    border: 1px solid #ccc;
    font-size: 13px;
    height: 26px;
    margin: 0;
    padding: 3px 5px;
    width: 170px;
}
.ql-snow .ql-tooltip a.ql-preview {
    display: inline-block;
    max-width: 200px;
    overflow-x: hidden;
    text-overflow: ellipsis;
    vertical-align: top;
}
.ql-snow .ql-tooltip a.ql-action::after {
    border-inline-end: 1px solid #ccc;
    content: 'Edit';
    margin-inline-start: 16px;
    padding-inline-end: 8px;
}
.ql-snow .ql-tooltip a.ql-remove::before {
    content: 'Remove';
    margin-inline-start: 8px;
}
.ql-snow .ql-tooltip a {
    line-height: 26px;
}
.ql-snow .ql-tooltip.ql-editing a.ql-preview,
.ql-snow .ql-tooltip.ql-editing a.ql-remove {
    display: none;
}
.ql-snow .ql-tooltip.ql-editing input[type='text'] {
    display: inline-block;
}
.ql-snow .ql-tooltip.ql-editing a.ql-action::after {
    border-inline-end: 0;
    content: 'Save';
    padding-inline-end: 0;
}
.ql-snow .ql-tooltip[data-mode='link']::before {
    content: 'Enter link:';
}
.ql-snow .ql-tooltip[data-mode='formula']::before {
    content: 'Enter formula:';
}
.ql-snow .ql-tooltip[data-mode='video']::before {
    content: 'Enter video:';
}
.ql-snow a {
    color: #06c;
}
.ql-container.ql-snow {
    border: 1px solid #ccc;
}

.p-editor .p-editor-toolbar {
    background: ${e("editor.toolbar.background")};
    border-start-end-radius: ${e("editor.toolbar.border.radius")};
    border-start-start-radius: ${e("editor.toolbar.border.radius")};
}

.p-editor .p-editor-toolbar.ql-snow {
    border: 1px solid ${e("editor.toolbar.border.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-stroke {
    stroke: ${e("editor.toolbar.item.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-fill {
    fill: ${e("editor.toolbar.item.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker .ql-picker-label {
    border: 0 none;
    color: ${e("editor.toolbar.item.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker .ql-picker-label:hover {
    color: ${e("editor.toolbar.item.hover.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker .ql-picker-label:hover .ql-stroke {
    stroke: ${e("editor.toolbar.item.hover.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker .ql-picker-label:hover .ql-fill {
    fill: ${e("editor.toolbar.item.hover.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-label {
    color: ${e("editor.toolbar.item.active.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-label .ql-stroke {
    stroke: ${e("editor.toolbar.item.active.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-label .ql-fill {
    fill: ${e("editor.toolbar.item.active.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-options {
    background: ${e("editor.overlay.background")};
    border: 1px solid ${e("editor.overlay.border.color")};
    box-shadow: ${e("editor.overlay.shadow")};
    border-radius: ${e("editor.overlay.border.radius")};
    padding: ${e("editor.overlay.padding")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-options .ql-picker-item {
    color: ${e("editor.overlay.option.color")};
    border-radius: ${e("editor.overlay.option.border.radius")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker.ql-expanded .ql-picker-options .ql-picker-item:hover {
    background: ${e("editor.overlay.option.focus.background")};
    color: ${e("editor.overlay.option.focus.color")};
}

.p-editor .p-editor-toolbar.ql-snow .ql-picker.ql-expanded:not(.ql-icon-picker) .ql-picker-item {
    padding: ${e("editor.overlay.option.padding")};
}

.p-editor .p-editor-content {
    border-end-end-radius: ${e("editor.content.border.radius")};
    border-end-start-radius: ${e("editor.content.border.radius")};
}

.p-editor .p-editor-content.ql-snow {
    border: 1px solid ${e("editor.content.border.color")};
}

.p-editor .p-editor-content .ql-editor {
    background: ${e("editor.content.background")};
    color: ${e("editor.content.color")};
    border-end-end-radius: ${e("editor.content.border.radius")};
    border-end-start-radius: ${e("editor.content.border.radius")};
}

.p-editor .ql-snow.ql-toolbar button:hover,
.p-editor .ql-snow.ql-toolbar button:focus {
    color: ${e("editor.toolbar.item.hover.color")};
}

.p-editor .ql-snow.ql-toolbar button:hover .ql-stroke,
.p-editor .ql-snow.ql-toolbar button:focus .ql-stroke {
    stroke: ${e("editor.toolbar.item.hover.color")};
}

.p-editor .ql-snow.ql-toolbar button:hover .ql-fill,
.p-editor .ql-snow.ql-toolbar button:focus .ql-fill {
    fill: ${e("editor.toolbar.item.hover.color")};
}

.p-editor .ql-snow.ql-toolbar button.ql-active,
.p-editor .ql-snow.ql-toolbar .ql-picker-label.ql-active,
.p-editor .ql-snow.ql-toolbar .ql-picker-item.ql-selected {
    color: ${e("editor.toolbar.item.active.color")};
}

.p-editor .ql-snow.ql-toolbar button.ql-active .ql-stroke,
.p-editor .ql-snow.ql-toolbar .ql-picker-label.ql-active .ql-stroke,
.p-editor .ql-snow.ql-toolbar .ql-picker-item.ql-selected .ql-stroke {
    stroke: ${e("editor.toolbar.item.active.color")};
}

.p-editor .ql-snow.ql-toolbar button.ql-active .ql-fill,
.p-editor .ql-snow.ql-toolbar .ql-picker-label.ql-active .ql-fill,
.p-editor .ql-snow.ql-toolbar .ql-picker-item.ql-selected .ql-fill {
    fill: ${e("editor.toolbar.item.active.color")};
}

.p-editor .ql-snow.ql-toolbar button.ql-active .ql-picker-label,
.p-editor .ql-snow.ql-toolbar .ql-picker-label.ql-active .ql-picker-label,
.p-editor .ql-snow.ql-toolbar .ql-picker-item.ql-selected .ql-picker-label {
    color: ${e("editor.toolbar.item.active.color")};
}
`,Ze={root:function(r){var c=r.instance;return["p-editor",{"p-invalid":c.$invalid}]},toolbar:"p-editor-toolbar",content:"p-editor-content"},el=xe.extend({name:"editor",style:Xe,classes:Ze}),ll={name:"BaseEditor",extends:Se,props:{placeholder:String,readonly:Boolean,formats:Array,editorStyle:null,modules:null},style:el,provide:function(){return{$pcEditor:this,$parentInstance:this}}};function U(e){"@babel/helpers - typeof";return U=typeof Symbol=="function"&&typeof Symbol.iterator=="symbol"?function(r){return typeof r}:function(r){return r&&typeof Symbol=="function"&&r.constructor===Symbol&&r!==Symbol.prototype?"symbol":typeof r},U(e)}function pe(e,r){var c=Object.keys(e);if(Object.getOwnPropertySymbols){var q=Object.getOwnPropertySymbols(e);r&&(q=q.filter(function(k){return Object.getOwnPropertyDescriptor(e,k).enumerable})),c.push.apply(c,q)}return c}function nl(e){for(var r=1;r<arguments.length;r++){var c=arguments[r]!=null?arguments[r]:{};r%2?pe(Object(c),!0).forEach(function(q){ol(e,q,c[q])}):Object.getOwnPropertyDescriptors?Object.defineProperties(e,Object.getOwnPropertyDescriptors(c)):pe(Object(c)).forEach(function(q){Object.defineProperty(e,q,Object.getOwnPropertyDescriptor(c,q))})}return e}function ol(e,r,c){return(r=tl(r))in e?Object.defineProperty(e,r,{value:c,enumerable:!0,configurable:!0,writable:!0}):e[r]=c,e}function tl(e){var r=rl(e,"string");return U(r)=="symbol"?r:r+""}function rl(e,r){if(U(e)!="object"||!e)return e;var c=e[Symbol.toPrimitive];if(c!==void 0){var q=c.call(e,r);if(U(q)!="object")return q;throw new TypeError("@@toPrimitive must return a primitive value.")}return(r==="string"?String:Number)(e)}var ue=function(){try{return window.Quill}catch{return null}}(),be={name:"Editor",extends:ll,inheritAttrs:!1,emits:["text-change","selection-change","load"],quill:null,watch:{modelValue:function(r,c){r!==c&&this.quill&&!this.quill.hasFocus()&&this.renderValue(r)},readonly:function(){this.handleReadOnlyChange()}},mounted:function(){var r=this,c={modules:nl({toolbar:this.$refs.toolbarElement},this.modules),readOnly:this.readonly,theme:"snow",formats:this.formats,placeholder:this.placeholder};ue?(this.quill=new ue(this.$refs.editorElement,c),this.initQuill(),this.handleLoad()):$e(()=>import("./quill-CyBI07AH.js").then(q=>q.q),[]).then(function(q){q&&ze(r.$refs.editorElement)&&(q.default?r.quill=new q.default(r.$refs.editorElement,c):r.quill=new q(r.$refs.editorElement,c),r.initQuill())}).then(function(){r.handleLoad()})},beforeUnmount:function(){this.quill=null},methods:{renderValue:function(r){if(this.quill)if(r){var c=this.quill.clipboard.convert({html:r});this.quill.setContents(c)}else this.quill.setText("")},initQuill:function(){var r=this;this.renderValue(this.d_value),this.quill.on("text-change",function(c,q,k){if(k==="user"){var v=r.quill.getSemanticHTML(),$=r.quill.getText().trim();v==="<p><br></p>"&&(v=""),r.writeValue(v),r.$emit("text-change",{htmlValue:v,textValue:$,delta:c,source:k,instance:r.quill})}}),this.quill.on("selection-change",function(c,q,k){var v=r.quill.getSemanticHTML(),$=r.quill.getText().trim();r.$emit("selection-change",{htmlValue:v,textValue:$,range:c,oldRange:q,source:k,instance:r.quill})})},handleLoad:function(){this.quill&&this.quill.getModule("toolbar")&&this.$emit("load",{instance:this.quill})},handleReadOnlyChange:function(){this.quill&&this.quill.enable(!this.readonly)}}};function il(e,r,c,q,k,v){return g(),y("div",p({class:e.cx("root")},e.ptmi("root")),[n("div",p({ref:"toolbarElement",class:e.cx("toolbar")},e.ptm("toolbar")),[Ce(e.$slots,"toolbar",{},function(){return[n("span",p({class:"ql-formats"},e.ptm("formats")),[n("select",p({class:"ql-header",defaultValue:"0"},e.ptm("header")),[n("option",p({value:"1"},e.ptm("option")),"Heading",16),n("option",p({value:"2"},e.ptm("option")),"Subheading",16),n("option",p({value:"0"},e.ptm("option")),"Normal",16)],16),n("select",p({class:"ql-font"},e.ptm("font")),[n("option",Te(Ve(e.ptm("option"))),null,16),n("option",p({value:"serif"},e.ptm("option")),null,16),n("option",p({value:"monospace"},e.ptm("option")),null,16)],16)],16),n("span",p({class:"ql-formats"},e.ptm("formats")),[n("button",p({class:"ql-bold",type:"button"},e.ptm("bold")),null,16),n("button",p({class:"ql-italic",type:"button"},e.ptm("italic")),null,16),n("button",p({class:"ql-underline",type:"button"},e.ptm("underline")),null,16)],16),n("span",p({class:"ql-formats"},e.ptm("formats")),[n("select",p({class:"ql-color"},e.ptm("color")),null,16),n("select",p({class:"ql-background"},e.ptm("background")),null,16)],16),n("span",p({class:"ql-formats"},e.ptm("formats")),[n("button",p({class:"ql-list",value:"ordered",type:"button"},e.ptm("list")),null,16),n("button",p({class:"ql-list",value:"bullet",type:"button"},e.ptm("list")),null,16),n("select",p({class:"ql-align"},e.ptm("select")),[n("option",p({defaultValue:""},e.ptm("option")),null,16),n("option",p({value:"center"},e.ptm("option")),null,16),n("option",p({value:"right"},e.ptm("option")),null,16),n("option",p({value:"justify"},e.ptm("option")),null,16)],16)],16),n("span",p({class:"ql-formats"},e.ptm("formats")),[n("button",p({class:"ql-link",type:"button"},e.ptm("link")),null,16),n("button",p({class:"ql-image",type:"button"},e.ptm("image")),null,16),n("button",p({class:"ql-code-block",type:"button"},e.ptm("codeBlock")),null,16)],16),n("span",p({class:"ql-formats"},e.ptm("formats")),[n("button",p({class:"ql-clean",type:"button"},e.ptm("clean")),null,16)],16)]})],16),n("div",p({ref:"editorElement",class:e.cx("content"),style:e.editorStyle},e.ptm("content")),null,16)],16)}be.render=il;function al(e){return le.get("/report-templates",{params:e})}function sl(e){return le.post("/report-templates",e)}function dl(e){return le.delete(`/report-templates/${e}`)}const ql={class:"card"},cl={class:"flex items-center gap-3"},pl={class:"flex flex-wrap gap-2"},ul={class:"grid grid-cols-12 gap-4",style:{height:"600px"}},bl={class:"col-span-12 lg:col-span-3 flex flex-col gap-3 border border-surface-200 dark:border-surface-700 rounded-lg p-3 overflow-y-auto"},ml={class:"flex items-center justify-between gap-2"},fl={class:"text-sm font-medium text-surface-600"},vl={class:"flex flex-wrap gap-1"},kl={key:0,class:"text-sm text-surface-400 p-3 text-center"},wl={key:1,class:"text-sm text-surface-400 p-3 text-center"},gl={key:2,class:"grid grid-cols-2 gap-3"},hl=["onClick"],yl={class:"w-[150px] h-[212px] mx-auto bg-white overflow-hidden"},xl=["innerHTML"],$l={key:0,class:"pi pi-check absolute top-1 right-1 text-primary bg-white rounded-full text-xs p-0.5"},zl={class:"text-xs text-center mt-1 truncate"},Cl={class:"col-span-12 lg:col-span-6 flex flex-col border border-surface-200 dark:border-surface-700 rounded-lg overflow-hidden"},Tl={class:"flex items-center gap-2 p-2 border-b border-surface-200 dark:border-surface-700 bg-surface-50 dark:bg-surface-800"},Vl={class:"flex-1 p-4 overflow-y-auto"},Sl={style:{height:"100%"}},Ll={class:"col-span-12 lg:col-span-3 border border-surface-200 dark:border-surface-700 rounded-lg p-4 overflow-y-auto"},Pl={class:"text-sm font-medium text-surface-600 mb-3"},El={class:"flex flex-col gap-3"},jl={class:"text-xs text-surface-500 block mb-1"},Fl={class:"text-xs text-surface-500 block mb-1"},Ol={class:"text-xs text-surface-500 block mb-1"},Ml={class:"text-xs text-surface-500 block mb-1"},Hl={class:"grid grid-cols-2 gap-2"},Rl={class:"text-xs text-surface-500 block mb-1"},Ul={class:"text-xs text-surface-500 block mb-1"},Dl={class:"text-xs text-surface-500 block mb-1"},Al={class:"text-xs text-surface-500 block mb-1"},Nl={class:"text-xs text-surface-500 block mb-1"},Bl={class:"flex flex-col gap-3"},Il={class:"text-xs text-surface-500 block mb-1"},_l={class:"text-xs text-surface-500 block mb-1"},Ql=["innerHTML"],Jl={__name:"Editor",setup(e){const r=Oe(),c=Ne(),q=Pe(),k=Ee(),v=b(!1),$=b(""),ne=b(!1),oe=b(!1),z=r.params.id?Number(r.params.id):null,C=b(o("reports.untitled")),te=["finance","sales","marketing","hr","ops","general"],re=i=>o(`reports.tplCategory${i.charAt(0).toUpperCase()}${i.slice(1)}`),I=b([]),_=b(!1),D=b("system"),T=b("all"),Q=b(""),V=b(null),R=b(!1),A=b(""),J=b("finance"),S=b("A4"),me=b(["A4","A3","Letter","Legal"]),L=b("Portrait"),fe=b(["Portrait","Landscape"]),P=b(25),E=b(25),j=b(20),F=b(20),O=b(""),M=b(""),H=b("Professional"),h=b("");b(["PDF","Word","PPT"]),b("PDF");const K=i=>i.nameKey?o(`reports.${i.nameKey}`):i.name,ie=je(()=>{const i=Q.value.trim().toLowerCase();return I.value.filter(l=>{if((D.value==="system"?!l.isSystem:l.isSystem)||T.value!=="all"&&l.category!==T.value)return!1;const s=K(l).toLowerCase();return!(i&&!s.includes(i))})});async function G(){_.value=!0;try{const i=await al();I.value=i.data||[];const l=I.value.find(s=>s.id===V.value);V.value&&!l&&(V.value=null)}catch(i){console.error("Failed to load templates",i),q.add({severity:"error",summary:o("reports.templateLoadFailed"),detail:o("reports.templateLoadFailedMsg"),life:3e3})}finally{_.value=!1}}Fe(async()=>{if(z){ne.value=!0;try{const l=(await Ke(z)).data;C.value=l.name||l.title||o("reports.untitled");let s=l.templateConfigJson;if(typeof s=="string")try{s=JSON.parse(s)}catch{s={}}h.value=(s==null?void 0:s.content)||l.content||"",s&&(S.value=s.pageSize||"A4",L.value=s.orientation||"Portrait",P.value=s.marginTop??25,E.value=s.marginBottom??25,j.value=s.marginLeft??20,F.value=s.marginRight??20,O.value=s.headerText||"",M.value=s.footerText||"",H.value=s.styleTemplate||"Professional")}catch(i){console.error("Failed to load report:",i)}finally{ne.value=!1}}G()});function ve(i){const l=()=>{h.value=i.contentHtml||"",H.value=i.styleTemplate||"Professional",S.value=i.pageSize||"A4",L.value=i.orientation||"Portrait",P.value=i.marginTop??25,E.value=i.marginBottom??25,j.value=i.marginLeft??20,F.value=i.marginRight??20,O.value=i.headerText||"",M.value=i.footerText||"",C.value=K(i),V.value=i.id};h.value&&i.contentHtml!==h.value?k.require({message:o("reports.applyTemplateConfirm"),header:o("common.confirm"),icon:"pi pi-exclamation-triangle",acceptLabel:o("common.yes"),rejectLabel:o("common.no"),accept:l}):l()}function ke(i){k.require({message:o("reports.templateDeleteConfirm"),header:o("common.confirm"),icon:"pi pi-exclamation-triangle",acceptLabel:o("common.delete"),rejectLabel:o("common.cancel"),accept:async()=>{var l,s;try{await dl(i.id),await G(),q.add({severity:"success",summary:o("reports.templateDeleted"),detail:o("reports.templateDeletedMsg"),life:2500})}catch(m){console.error("Failed to delete template",m),q.add({severity:"error",summary:o("reports.templateDeleteFailed"),detail:((s=(l=m==null?void 0:m.response)==null?void 0:l.data)==null?void 0:s.message)||o("reports.templateDeleteFailedMsg"),life:3e3})}}})}async function we(){var l,s,m;const i=A.value.trim();if(!i){q.add({severity:"warn",summary:o("reports.saveAsTemplate"),detail:o("reports.templateName"),life:2500});return}try{const u={name:i,category:J.value,contentHtml:h.value,styleTemplate:H.value,pageSize:S.value,orientation:L.value,marginTop:P.value,marginBottom:E.value,marginLeft:j.value,marginRight:F.value,headerText:O.value,footerText:M.value},w=await sl(u);(l=w==null?void 0:w.data)!=null&&l.id?(q.add({severity:"success",summary:o("reports.templateSaved"),detail:o("reports.templateSavedMsg"),life:2500}),R.value=!1,A.value="",D.value="mine",await G()):q.add({severity:"error",summary:o("reports.templateSaveFailed"),detail:o("reports.templateSaveFailedMsg"),life:3e3})}catch(u){console.error("Failed to save template",u),q.add({severity:"error",summary:o("reports.templateSaveFailed"),detail:((m=(s=u==null?void 0:u.response)==null?void 0:s.data)==null?void 0:m.message)||o("reports.templateSaveFailedMsg"),life:3e3})}}async function ge(){oe.value=!0;try{const i={pageSize:S.value,orientation:L.value,marginTop:P.value,marginBottom:E.value,marginLeft:j.value,marginRight:F.value,headerText:O.value,footerText:M.value,styleTemplate:H.value,content:h.value},l={name:C.value,description:C.value,reportType:"PDF",templateConfigJson:JSON.stringify(i)};if(z)await Ge(z,l);else{const s=await We(l);s&&s.data&&s.data.id&&c.replace(`/reports/edit/${s.data.id}`)}q.add({severity:"success",summary:o("reports.saved"),detail:o("reports.savedMsg"),life:3e3})}catch(i){console.error("Failed to save report:",i),q.add({severity:"error",summary:o("reports.saveFailed"),detail:i.message||o("reports.saveFailedMsg"),life:3e3})}finally{oe.value=!1}}function he(){$.value=h.value||o("reports.noContent"),v.value=!0}async function N(i){if(!z){q.add({severity:"warn",summary:o("reports.saveFirst"),detail:o("reports.saveFirstExport"),life:3e3});return}try{const l=await Ye(z,i),s=window.URL.createObjectURL(l),m=document.createElement("a");m.href=s,m.setAttribute("download",`report.${i.toLowerCase()}`),document.body.appendChild(m),m.click(),document.body.removeChild(m),window.URL.revokeObjectURL(s),q.add({severity:"success",summary:o("reports.exported"),detail:o("reports.exportedAs",{format:i}),life:3e3})}catch(l){console.error("Failed to export report:",l),q.add({severity:"error",summary:o("reports.exportFailed"),detail:l.message||o("reports.exportFailedMsg"),life:3e3})}}return(i,l)=>{const s=Je,m=Me,u=He,w=Qe,ye=_e,ae=Re,W=Ie,B=Be,Y=Ue;return g(),y(Z,null,[n("div",ql,[a(s),a(ye,{class:"mb-4"},{start:x(()=>[n("div",cl,[l[34]||(l[34]=n("i",{class:"pi pi-file-edit text-primary text-xl"},null,-1)),a(m,{modelValue:C.value,"onUpdate:modelValue":l[0]||(l[0]=t=>C.value=t),class:"w-64"},null,8,["modelValue"])])]),end:x(()=>[n("div",pl,[a(u,{label:d(o)("common.save"),icon:"pi pi-check",severity:"primary",onClick:ge},null,8,["label"]),a(u,{label:d(o)("common.preview"),icon:"pi pi-eye",severity:"secondary",outlined:"",onClick:he},null,8,["label"]),a(w,{layout:"vertical"}),a(u,{label:"PDF",icon:"pi pi-file-pdf",severity:"danger",outlined:"",onClick:l[1]||(l[1]=t=>N("PDF"))}),a(u,{label:"Word",icon:"pi pi-file-word",severity:"info",outlined:"",onClick:l[2]||(l[2]=t=>N("Word"))}),a(u,{label:"PPT",icon:"pi pi-file-powerpoint",severity:"warn",outlined:"",onClick:l[3]||(l[3]=t=>N("PPT"))}),a(u,{label:d(o)("reports.print"),icon:"pi pi-print",severity:"contrast",outlined:"",onClick:l[4]||(l[4]=t=>N("PDF"))},null,8,["label"])])]),_:1}),n("div",ul,[n("div",bl,[n("div",ml,[n("span",fl,f(d(o)("reports.templateLibrary")),1),a(u,{label:d(o)("reports.saveAsTemplate"),icon:"pi pi-save",size:"small",text:"",severity:"secondary",onClick:l[5]||(l[5]=t=>R.value=!0)},null,8,["label"])]),a(ae,{modelValue:D.value,"onUpdate:modelValue":l[6]||(l[6]=t=>D.value=t),options:[{label:d(o)("reports.systemTemplates"),value:"system"},{label:d(o)("reports.myTemplates"),value:"mine"}],optionLabel:"label",optionValue:"value",class:"w-full"},null,8,["modelValue","options"]),a(m,{modelValue:Q.value,"onUpdate:modelValue":l[7]||(l[7]=t=>Q.value=t),placeholder:d(o)("reports.searchTemplates"),class:"w-full",size:"small"},null,8,["modelValue","placeholder"]),n("div",vl,[a(u,{label:d(o)("reports.tplCategoryAll"),size:"small",text:"",rounded:"",class:X(T.value==="all"?"text-primary font-medium":"text-surface-500"),onClick:l[8]||(l[8]=t=>T.value="all")},null,8,["label","class"]),(g(),y(Z,null,de(te,t=>a(u,{key:t,label:re(t),size:"small",text:"",rounded:"",class:X(T.value===t?"text-primary font-medium":"text-surface-500"),onClick:se=>T.value=t},null,8,["label","class","onClick"])),64))]),_.value?(g(),y("div",kl,f(d(o)("common.loading")),1)):ie.value.length?(g(),y("div",gl,[(g(!0),y(Z,null,de(ie.value,t=>(g(),y("div",{key:t.id,class:"cursor-pointer group",onClick:se=>ve(t)},[n("div",{class:X(["relative rounded-lg border overflow-hidden",V.value===t.id?"border-primary":"border-surface-200 dark:border-surface-700"])},[n("div",yl,[n("div",{class:"a4-preview",innerHTML:t.contentHtml||""},null,8,xl)]),V.value===t.id?(g(),y("i",$l)):qe("",!0),t.isSystem?qe("",!0):(g(),De(u,{key:1,icon:"pi pi-times",rounded:"",text:"",severity:"danger",size:"small",class:"absolute top-1 left-1 opacity-0 group-hover:opacity-100",onClick:Ae(se=>ke(t),["stop"])},null,8,["onClick"]))],2),n("div",zl,f(K(t)),1)],8,hl))),128))])):(g(),y("div",wl,f(d(o)("reports.templateEmpty")),1))]),n("div",Cl,[n("div",Tl,[a(u,{icon:"pi pi-bold",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[9]||(l[9]=t=>i.document.execCommand("bold"))}),a(u,{icon:"pi pi-italic",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[10]||(l[10]=t=>i.document.execCommand("italic"))}),a(u,{icon:"pi pi-underline",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[11]||(l[11]=t=>i.document.execCommand("underline"))}),a(w,{layout:"vertical"}),a(u,{icon:"pi pi-align-left",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[12]||(l[12]=t=>i.document.execCommand("justifyLeft"))}),a(u,{icon:"pi pi-align-center",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[13]||(l[13]=t=>i.document.execCommand("justifyCenter"))}),a(u,{icon:"pi pi-align-right",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[14]||(l[14]=t=>i.document.execCommand("justifyRight"))}),a(w,{layout:"vertical"}),ee(a(u,{icon:"pi pi-chart-bar",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[15]||(l[15]=t=>i.document.execCommand("insertHTML",!1,"<p>[Chart placeholder]</p>"))},null,512),[[Y,d(o)("reports.insertChart"),void 0,{top:!0}]]),ee(a(u,{icon:"pi pi-table",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[16]||(l[16]=t=>i.document.execCommand("insertHTML",!1,"<table border=1><tr><td>Data</td></tr></table>"))},null,512),[[Y,d(o)("reports.insertTable"),void 0,{top:!0}]]),ee(a(u,{icon:"pi pi-image",severity:"secondary",text:"",rounded:"",size:"small",onClick:l[17]||(l[17]=t=>i.document.execCommand("insertHTML",!1,"<img src='https://placehold.co/400x200' alt='placeholder' />"))},null,512),[[Y,d(o)("reports.insertImage"),void 0,{top:!0}]])]),n("div",Vl,[n("div",Sl,[a(d(be),{modelValue:h.value,"onUpdate:modelValue":l[18]||(l[18]=t=>h.value=t),placeholder:d(o)("reports.editorPlaceholder")},null,8,["modelValue","placeholder"])])])]),n("div",Ll,[n("div",Pl,f(d(o)("reports.pageSettings")),1),n("div",El,[n("div",null,[n("label",jl,f(d(o)("reports.pageSize")),1),a(W,{modelValue:S.value,"onUpdate:modelValue":l[19]||(l[19]=t=>S.value=t),options:me.value,class:"w-full"},null,8,["modelValue","options"])]),n("div",null,[n("label",Fl,f(d(o)("reports.orientation")),1),a(ae,{modelValue:L.value,"onUpdate:modelValue":l[20]||(l[20]=t=>L.value=t),options:fe.value,class:"w-full"},null,8,["modelValue","options"])]),a(w),n("div",null,[n("label",Ol,f(d(o)("reports.marginTop")),1),a(B,{modelValue:P.value,"onUpdate:modelValue":l[21]||(l[21]=t=>P.value=t),min:0,max:100,class:"w-full"},null,8,["modelValue"])]),n("div",null,[n("label",Ml,f(d(o)("reports.marginBottom")),1),a(B,{modelValue:E.value,"onUpdate:modelValue":l[22]||(l[22]=t=>E.value=t),min:0,max:100,class:"w-full"},null,8,["modelValue"])]),n("div",Hl,[n("div",null,[n("label",Rl,f(d(o)("reports.marginLeft")),1),a(B,{modelValue:j.value,"onUpdate:modelValue":l[23]||(l[23]=t=>j.value=t),min:0,max:100,class:"w-full"},null,8,["modelValue"])]),n("div",null,[n("label",Ul,f(d(o)("reports.marginRight")),1),a(B,{modelValue:F.value,"onUpdate:modelValue":l[24]||(l[24]=t=>F.value=t),min:0,max:100,class:"w-full"},null,8,["modelValue"])])]),a(w),n("div",null,[n("label",Dl,f(d(o)("reports.header")),1),a(m,{modelValue:O.value,"onUpdate:modelValue":l[25]||(l[25]=t=>O.value=t),class:"w-full",placeholder:d(o)("reports.headerPlaceholder")},null,8,["modelValue","placeholder"])]),n("div",null,[n("label",Al,f(d(o)("reports.footer")),1),a(m,{modelValue:M.value,"onUpdate:modelValue":l[26]||(l[26]=t=>M.value=t),class:"w-full",placeholder:d(o)("reports.footerPlaceholder")},null,8,["modelValue","placeholder"])]),a(w),n("div",null,[n("label",Nl,f(d(o)("reports.styleTemplate")),1),a(W,{modelValue:H.value,"onUpdate:modelValue":l[27]||(l[27]=t=>H.value=t),options:["Professional","Modern","Minimal","Bold","Elegant"],class:"w-full"},null,8,["modelValue"])])])])])]),a(d(ce),{visible:R.value,"onUpdate:visible":l[31]||(l[31]=t=>R.value=t),header:d(o)("reports.saveAsTemplate"),modal:!0,style:{width:"420px"}},{footer:x(()=>[a(u,{label:d(o)("common.cancel"),icon:"pi pi-times",severity:"secondary",onClick:l[30]||(l[30]=t=>R.value=!1)},null,8,["label"]),a(u,{label:d(o)("reports.saveAsTemplate"),icon:"pi pi-save",severity:"primary",onClick:we},null,8,["label"])]),default:x(()=>[n("div",Bl,[n("div",null,[n("label",Il,f(d(o)("reports.templateName")),1),a(m,{modelValue:A.value,"onUpdate:modelValue":l[28]||(l[28]=t=>A.value=t),class:"w-full"},null,8,["modelValue"])]),n("div",null,[n("label",_l,f(d(o)("reports.selectCategory")),1),a(W,{modelValue:J.value,"onUpdate:modelValue":l[29]||(l[29]=t=>J.value=t),options:te,class:"w-full"},{option:x(({option:t})=>[n("span",null,f(re(t)),1)]),_:1},8,["modelValue"])])])]),_:1},8,["visible","header"]),a(d(ce),{visible:v.value,"onUpdate:visible":l[33]||(l[33]=t=>v.value=t),header:d(o)("reports.previewTitle"),modal:!0,style:{width:"800px"}},{footer:x(()=>[a(u,{label:d(o)("common.cancel"),icon:"pi pi-times",severity:"secondary",onClick:l[32]||(l[32]=t=>v.value=!1)},null,8,["label"])]),default:x(()=>[n("div",{class:"p-4 border border-surface-200 dark:border-surface-700 rounded",innerHTML:$.value},null,8,Ql)]),_:1},8,["visible","header"])],64)}}},rn=Le(Jl,[["__scopeId","data-v-eae677d2"]]);export{rn as default};
