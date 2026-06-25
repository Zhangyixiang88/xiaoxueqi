import{e}from"./index-B75jL8ZW.js";const t={search:a=>e.get("/search",{params:a}),categories:()=>e.get("/categories"),tags:a=>e.get("/tags",{params:a?{categoryId:a}:{}})};export{t as c};
