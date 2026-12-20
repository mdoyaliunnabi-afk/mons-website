const fs=require("node:fs");
const vm=require("node:vm");
const html=fs.readFileSync("mons-pharmacy/index.html","utf8");
const scripts=[...html.matchAll(/<script>([\\s\\S]*?)<\\/script>/g)];
if(!scripts.length) throw new Error("Inline app script not found");
new vm.Script(scripts[scripts.length-1][1],{filename:"mons-pharmacy-inline.js"});
console.log("MONS Pharmacy inline JavaScript syntax OK");
