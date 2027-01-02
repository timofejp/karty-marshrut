// trackgeo.json (Overture) -> assets/borders.bin, assets/flags, assets/names.json
const fs=require('fs');const [,,geo,flags]=process.argv;
const C=JSON.parse(fs.readFileSync(geo)).c;const codes=Object.keys(C).sort();
let size=4;for(const c of codes){size+=2+4;for(const r of C[c])size+=4+r.length*4}
const b=Buffer.alloc(size);let o=b.writeInt32BE(codes.length,0);
const ru=new Intl.DisplayNames(['ru'],{type:'region'}),names={};
for(const c of codes){b.write(c,o,'ascii');o+=2;o=b.writeInt32BE(C[c].length,o);
 for(const r of C[c]){o=b.writeInt32BE(r.length/2,o);let x=0,y=0;for(let i=0;i<r.length;i+=2){x+=r[i];y+=r[i+1];o=b.writeInt32BE(x,o);o=b.writeInt32BE(y,o)}}
 names[c]=c==='BA'?'Босния':c==='GB'?'Британия':ru.of(c);
 const f=`${flags}/${c.toLowerCase()}.svg`;if(fs.existsSync(f))fs.copyFileSync(f,`assets/flags/${c}.svg`);else console.log('нет флага',c)}
fs.writeFileSync('assets/borders.bin',b);fs.writeFileSync('assets/names.json',JSON.stringify(names));
console.log(codes.length,b.length,codes.join(' '))
