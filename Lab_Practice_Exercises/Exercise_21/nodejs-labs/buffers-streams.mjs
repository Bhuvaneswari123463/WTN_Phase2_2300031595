import {createReadStream} from 'node:fs';import {readFile} from 'node:fs/promises';import assert from 'node:assert/strict';
const buffer=Buffer.from('Student Management','utf8');
console.log('Buffer length:',buffer.length,'Decoded:',buffer.toString());
const file=new URL('./students.json',import.meta.url);
const parts=[];for await(const chunk of createReadStream(file))parts.push(chunk);
const streamed=Buffer.concat(parts).toString();const direct=await readFile(file,'utf8');
assert.equal(streamed,direct);console.log('Read through stream:',JSON.parse(streamed).length,'students');
