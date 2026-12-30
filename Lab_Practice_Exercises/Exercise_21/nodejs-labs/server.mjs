import http from 'node:http';
import {readFile} from 'node:fs/promises';
const students=JSON.parse(await readFile(new URL('./students.json',import.meta.url),'utf8'));
export function createServer(){
 return http.createServer((req,res)=>{
   res.setHeader('Content-Type','application/json');
   const path=new URL(req.url,'http://localhost').pathname;
   if(req.method!=='GET'){res.writeHead(405);return res.end(JSON.stringify({error:'Method not allowed'}));}
   if(path==='/students'){return res.end(JSON.stringify(students));}
   const match=path.match(/^\/students\/(\d+)$/);
   if(match){const student=students.find(s=>s.studentId===Number(match[1]));res.writeHead(student?200:404);return res.end(JSON.stringify(student||{error:'Not found'}));}
   if(path==='/'){return res.end(JSON.stringify({message:'Student JSON API'}));}
   res.writeHead(404);res.end(JSON.stringify({error:'Not found'}));
 });
}
if(process.argv[1]&&new URL('file://'+process.argv[1]).href===import.meta.url)createServer().listen(3000,()=>console.log('Node student server listening at http://localhost:3000'));
