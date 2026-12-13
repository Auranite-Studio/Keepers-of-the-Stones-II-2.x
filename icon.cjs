const fs = require('fs'), zlib = require('zlib');
const palette = {'.':'00000000',a:'741c0fff',b:'8e3a19ff',c:'ab6b27ff',d:'c29939ff',e:'ddc75aff',f:'e7db70ff',g:'f0ec98ff',h:'ffffffff',k:'660d0dff',s:'8b2219ff',r:'ac412aff',p:'cd6a3fff',l:'eaa068ff'};
const pixels = [
'................',
'..........bb....',
'.......bbbddb...',
'....bbbdeeeedb..',
'.bbbgggeeeeeeda.',
'bggggeeeeeeggeda',
'bdgggggggggeccda',
'bdbghhggeckkkcea',
'bcbbfedcbklppkea',
'bccbfecbbklprka.',
'.bcceeccdkpprk..',
'..bceeekkkprskkk',
'...bbaakllpprrsk',
'........kpprrsk.',
'.........kprsk..',
'..........ksk...'];
const u32=n=>{let b=Buffer.alloc(4);b.writeUInt32BE(n);return b};
function chunk(id,data){let block=Buffer.concat([Buffer.from(id),data]);return Buffer.concat([u32(data.length),block,u32(zlib.crc32(block))])}
function draw(size,file){let n=size*pixels.length,rows=[];for(const row of pixels){if(row.length!==pixels.length)throw Error(row);let line=Buffer.from('00'+Array.from(row,c=>palette[c].repeat(size)).join(''),'hex');for(let i=0;i<size;i++)rows.push(line)}fs.writeFileSync(file,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([u32(n),u32(n),Buffer.from([8,6,0,0,0])])),chunk('IDAT',zlib.deflateSync(Buffer.concat(rows))),chunk('IEND',Buffer.alloc(0))]))}
draw(1,'src/main/resources/assets/kots/textures/mob_effect/power_lock.png');draw(12,process.env.TEMP+'/opencode/energium-icon.png');
