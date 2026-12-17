// Run with Node 24 from the Daedalus root. Model coordinates are pixels relative to
// the display pivot. The renderer turns the item's -Z nose toward the rider's yaw.
import {mkdirSync, writeFileSync} from 'node:fs';
import {dirname} from 'node:path';
import {crc32, deflateSync} from 'node:zlib';
const root = 'src/main/resources/mounts/';
const index = [];
function emit(path, value) {
    index.push(path);
    mkdirSync(dirname(root + path), {recursive:true});
    writeFileSync(root + path, Buffer.isBuffer(value) ? value : JSON.stringify(value));
}
function word(n) {
    const bytes = Buffer.alloc(4);
    bytes.writeUInt32BE(n);
    return bytes;
}
function chunk(type, data) {
    const body = Buffer.concat([Buffer.from(type), data]);
    return Buffer.concat([word(data.length), body, word(crc32(body))]);
}
// Pixel motifs have directional highlights and dark joins. Each 16px material
// has its own edge treatment so leather, enamel and scales read differently.
function atlas(colors,id) {
    const raw = [];
    const marks = {
        wyrm:['01111110','12222221','12333321','12222221','01222210','20122102','32011023','22100122'],
        strider:['11131111','11131111','21131112','12131121','01233210','20133102','12033021','01233210'],
        ray:['12222111','22222112','22232222','22343222','22232221','12222211','11221111','11111111'],
        geode:['12222231','11222331','11123321','11233221','12332221','13322221','13222211','12222111']
    };
    for(let y=0;y<32;y++){
        raw.push(0);
        for(let x=0;x<64;x++){
            const tile=(y>>4)*4+(x>>4), u=x%16, v=y%16;
            const edge=Math.min(u,v,15-u,15-v);
            const rgb=Buffer.from(colors[tile],'hex');
            let delta=0;
            if(tile===0 || tile===2) {
                const px=(u+((v>>3)*4))%8;
                delta=[-27,-11,2,18,53][+marks[id][v%8][px]] + (7-v)*1.3;
                if(tile===2) delta*=.75;
            } else if(tile===5) {
                delta=edge===0?-32:edge===1?18:edge===2&&((u+v)%4<2)?80:0;
            } else if(tile===6) {
                delta=edge===0?-50:edge===1?32:((u+v)%11<3?22:-8);
            } else if(tile===4) {
                delta=edge===0?-55:edge<3?-12:32;
            } else if(tile!==7) delta=(7-v)*1.9+(edge===0?-14:0);
            for(const byte of rgb)raw.push(Math.round(Math.max(0,Math.min(255,byte+delta))));
        }
    }
    return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
        chunk('IHDR',Buffer.concat([word(64),word(32),Buffer.from([8,2,0,0,0])])),
        chunk('IDAT',deflateSync(Buffer.from(raw))),chunk('IEND',Buffer.alloc(0))]);
}
const coats = {
    chestnut:['487764','9b4935','525f70','254967'],
    gray:['8495ab','8290b0','758399'],
    white:['eddcc1','e5e3d2','c8c0ce'],
    black:['222437','281e3e','212534'],
    creamy:['ca8841','d29a55','aa7845'],
    brown:['875138','824252','704049'],
    dark_brown:['55303a','503146','493439']
};
const species = {
    wyrm:['1c3937','83aa80','f8e6ba','ffbc57'],
    strider:['301e32','d17949','f1d7ad','ffc45a'],
    geode:['242334','76648e','e5cef2','c196ff'],
    ray:['142a48','38878d','bfdfce','91e3cc']
};
let elements;
function box(c,x,y,z,w,h,d,angle=0,axis='x') {
    const from = [8+x-w/2,8+y-h/2,8+z-d/2], to = [8+x+w/2,8+y+h/2,8+z+d/2];
    if (Math.min(...from)<-16 || Math.max(...to)>32) throw Error(JSON.stringify({from,to}));
    const u=(c%4)*4,v=(c>>2)*8;
    const face=(a,b)=>({uv:[u,v,u+Math.min(4,a/2),v+Math.min(8,b)],texture:'#skin'});
    const part={from,to,faces:Object.fromEntries(['north','east','south','west','up','down'].map(k=>[k,k==='up'||k==='down'?face(w,d):face(k==='north'||k==='south'?w:d,h)]))};
    if (angle) part.rotation={origin:[8+x,8+y,8+z],angle,axis};
    if (c===4) part.light_emission=12;
    elements.push(part);
}
// 0 coat, 1 shadow, 2 accent, 3 pale, 4 glow, 5 leather, 6 brass, 7 pupil
function saddle() {
    box(5,0,2,0,13,3,12);
    box(1,0,4,0,10,1,9);
    for(const s of [-1,1]) {
        box(5,s*6,-1,0,2,6,6);
        box(6,s*7,-2,0,1,3,4);
        box(4,s*7.6,-2,0,.4,1.5,1.5,45);
    }
}
function wyrm() {
    box(0,0,-1,0,11,8,21);
    box(3,0,-4,0,8,3,19);
    box(0,0,2,-10,9,10,8,-22.5);
    box(0,0,6,-14,10,7,9);
    box(3,0,4,-19,8,4,7);
    box(1,0,6,-21,6,2,3);
    box(0,0,-2,13,8,6,8,22.5);
    box(2,0,-4,19,5,4,9);
    for(const s of [-1,1]) {
        box(1,4*s,7,-17,3,3,3);
        box(4,4*s,7,-18.5,2,1.6,1);
        box(7,4*s,7,-19.05,.65,1.5,.3);
        box(3,4*s,8.35,-18,3.8,.85,2,-s*22.5,'z');
        for(let j=0;j<3;j++) box(2,s*(5.7+j*.55),4+j,-8+j*2,1.5,3,7,-22.5);
        box(6,3*s,11,-12,2,8,2,45);
        box(3,4*s,14,-8,1,4,1,45);
        box(6,s*5,12,-11,2,9,2,s*-45,'z');
        box(3,s*8,16,-11,1,4,1,s*-22.5,'z');
        box(4,s*8,16,-11,1.4,1.4,1.4);
        box(2,s*6,7,-13,5,2,3,s*22.5,'z');
        box(2,s*5,6,-9,2,5,9,-22.5);
        box(6,s*4,2,-20,.7,6,.7);
        box(4,s*4,-1,-20,2,3,2);
        for(let i=0;i<4;i++) box(2,s*5.4,-1,i*5-7,1,3,3,45);
    }
    box(5,0,3,-1,12,2,23);
    for(const z of [-8,8]) {
        box(1,0,4,z,11,2,8);
        box(6,0,5,z+4,11,2,1);
    }
}
function strider() {
    box(0,0,-1,0,10,8,16);
    box(3,0,-3,-5,9,5,8);
    box(0,0,3,-9,6,13,6,-22.5);
    box(1,0,9,-12,8,6,8);
    box(6,0,8,-18,5,3,6);
    box(1,0,7,-21,3,3,2);
    for(const s of [-1,1]) {
        box(4,3.8*s,10,-14,1,2,3);
        box(3,3*s,10,-16,2,1.5,1,s*22.5,'z');
        box(7,3*s,10,-16.5,.8,1.4,.45);
        for(let j=0;j<4;j++) {
            box(j%2===0?2:0,s*(3+j),12-j*.6,-9+j,1.5,3,10,-22.5);
            box(j===0?6:1,s*(6+j),-1-j,6+j,2,2,13,22.5);
        }
        box(2,2*s,13,-8,2,3,12,-22.5);
        box(4,2*s,15,-3,1,2,5,-22.5);
        for(let i=0;i<3;i++) {
            box(i===1?4:2,s*(5+i),-i,-4+i*3,2,4,11,22.5);
            box(i===1?3:2,s*(2+i),-i,14-i,2,2,16,-22.5);
        }
    }
    saddle();
}
function geode() {
    box(1,0,-3,0,15,8,20);
    box(0,0,0,0,16,6,17);
    box(0,0,-2,-13,12,8,8);
    box(1,0,-4,-17,9,4,4);
    for (const s of [-1,1]) {
        box(4,4*s,-1,-17,3,1,1);
        box(2,4*s,.6,-16.5,5,2,3,-s*22.5,'z');
        box(6,7*s,-3,-12,1,2,8);
        box(2,6*s,5,6,3,9,3,-s*22.5,'z');
        box(4,7.8*s,9,6,2,3,2,-s*22.5,'z');
        box(3,6*s,-4,-16,2,6,2,22.5);
        for (let i=0;i<4;i++) {
            const z=i*6-9;
            box(2,7*s,0,z,4,6,5,22.5);
            box(4,8*s,2,z,1,5,2,s*-22.5,'z');
        }
        box(2,4*s,3,10,5,10,5,22.5);
        box(3,4*s,8,12,3,5,3,22.5);
    }
    saddle();
}
function ray() {
    box(0,0,0,0,22,5,21);
    box(3,0,-2,-4,18,3,16);
    box(2,0,0,14,5,2,18);
    for(const s of [-1,1]) {
        box(2,7*s,2,-13,7,5,10);
        box(3,8*s,3,-17,4,3,7,-22.5);
        box(4,10*s,4,-18,1,1,5,-22.5);
        box(2,11*s,3,-6,3,7,6,s*-22.5,'z');
        box(4,12*s,6,-6,1,2,5);
        box(1,7*s,4,-17,5,3,3);
        box(4,7*s,4,-18.5,3,1.5,1);
        box(3,10*s,0,-14,2,2,10,-22.5);
        box(6,9*s,2,0,2,2,18);
        for(let i=0;i<4;i++) box(4,10*s,2,i*4-7,1,1,2);
    }
}
function limb(id) {
    if(id==='ray') {
        for(let i=0;i<4;i++) {
            box(i===3?2:0,2+i*4,0,i*3,4,2,17-i*3);
            box(3,2+i*4,1,i*3-6+i,3,.5,1);
            box(4,2+i*4,1.1,i*3-3+i,1,.5,1);
            box(2,2+i*4,0,i*3+5,4,1,6-i);
        }
        return;
    }
    if(id==='wyrm') {
        box(2,0,0,4,5,2,13,-22.5);
        box(0,2,0,5,3,1,9,-22.5);
        box(6,0,2,8,4,1,2,-22.5);
        box(4,0,3,11,2,1,4,-22.5);
        box(3,0,1,6,2,2,7,-22.5);
        box(4,0,2,9,1,1,4);
    } else if(id==='strider') {
        box(0,0,-2,-1,5,6,6,22.5);
        box(2,0,-6,0,3,6,3,-45);
        box(6,0,-10,1,2,5,2,22.5);
        box(1,0,-12,-1,4,2,7);
        box(3,0,-12,-5,2,1,2);
    } else {
        box(0,0,-3,0,6,8,7);
        box(4,0,-6,0,6,1,6);
        box(1,0,-8,0,7,4,8);
        box(3,0,-9,-4,5,2,2);
    }
}
for(const [i,id] of Object.keys(species).entries()) {
    for(const [coat,colors] of Object.entries(coats)) {
        const texture='mount/'+id+'_'+coat;
        emit('textures/item/'+texture+'.png',atlas([colors[i] ?? colors[i%3],...species[id],'603a30','ca9856','120f1b'],id));
        for(const part of ['body','limb']) {
            elements=[];
            if(part==='body') ({wyrm,strider,geode,ray})[id]();
            else limb(id);
            const key=texture+'_'+part;
            if(coat==='chestnut') emit('models/mount/'+id+'_'+part+'.json',{elements});
            emit('models/'+key+'.json',{parent:'erethon:mount/'+id+'_'+part,textures:{skin:'erethon:item/'+texture,particle:'#skin'}});
            emit('items/'+key+'.json',{model:{type:'minecraft:model',model:'erethon:'+key}});
        }
    }
}
writeFileSync(root+'index.txt',index.join('\n')+'\n');
