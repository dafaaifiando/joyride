import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import vm from 'node:vm';
import {randomUUID} from 'node:crypto';

// Evaluate the same four bundled modules as the Android QuickJS host. No network.
const asset = name => readFileSync(new URL('../kernel/runtime/skydive/' + name, import.meta.url), 'utf8');
const program = 'const timing = ' + asset('timing.json') + ';\n' +
  ['commands','android','session','peer'].map(name => asset(name+'.mjs')
    .split('\n').filter(s => !s.startsWith('import ')).map(s=>s.replace(/^export /,'')).join('\n')).join('\n');
const plan = 'JR2-abcdef12 0 950 200 300;30 800 400 500 300 620;0 850 700 200 700 300;0 500 815 400;55 100 220 820';
async function boot(task) {
  const sent = [], calls = [], errors = [];
  let active = false;
  const context = vm.createContext({randomUUID,utf8Size:Buffer.byteLength,alarm(){},cancelAlarm(){},
    sendMessage:s=>sent.push(JSON.parse(s)), endCall:bad=>errors.push(bad), activate:()=>{active=true;},
    dispatch:(id,method,params)=>{
      calls.push({method, ...JSON.parse(params)});
      queueMicrotask(()=>context.receiveNative({type:'reply',id,value:true}));
    }});
  vm.runInContext(program,context);
  const event = data=>context.receiveNative({type:'event',value:JSON.stringify(data)});
  await context.receiveNative({type:'start', value:{task,id:'session',touchCode:'abcdef12'}});
  await event({type:'session.created',session:{id:'session'}});
  assert.equal(active,false);
  assert.equal(sent.length,1);
  assert.match(sent[0].text,/JR2-abcdef12/);
  if (task) assert.ok(sent[0].text.endsWith(task));
  await event({type:'input.accepted',delivery:'inference_transport',client_event_id:sent[0].event_id});
  await new Promise(resolve=>setImmediate(resolve));
  assert.ok(active);
  let sequence = 0;
  const frame = (stamp,window=5)=>context.receiveNative({type:'frame',value:{frame_id:stamp,
    input_video_capture_ntp_ms:stamp,input_window:window,width:500,height:900}});
  const execute = (text,stamp=101,type='computer.text')=>event({type:'computer.commands',batch_seq:sequence++,
    updates:[{op:'ready',command_id:String(sequence),input_video_capture_ntp_ms:stamp,command:{type,text}}]});
  await frame(101);
  return {calls,sent,errors,execute,frame,event};
}
for (const task of ['', 'Geser lima jari']) {
  test('automatic guidance and fresh-window dispatch in '+(task?'typed':'voice')+' mode',async()=>{
    const {calls,sent,errors,execute,frame}=await boot(task);
    await execute(plan);
    assert.equal(calls[0].method,'skydive_multi');
    assert.equal(calls[0].input_window,5);
    assert.equal(calls[0].text,plan);
    assert.equal(sent.at(-1).results[0].status,'succeeded');
    await execute(plan);
    assert.equal(calls.length,1);
    await frame(102);
    await execute('pesan biasa',102);
    assert.equal(calls[1].method,'type_text');
    assert.deepEqual(errors,[]);
  });
}
test('ignore guide-like labels, malformed reserved input and safety holds',async()=>{
  const {calls,event,execute,frame}=await boot('');
  await execute(plan,101,'computer.label');
  assert.equal(calls[0].method,'skydive_label');
  await frame(102);
  await execute('JR2-bad not a plan',102);
  await event({type:'computer.safety.started',check_id:'hold'});
  await frame(103);
  await assert.rejects(execute(plan,103), /Command delivery paused/);
  assert.equal(calls.length,1);
});
