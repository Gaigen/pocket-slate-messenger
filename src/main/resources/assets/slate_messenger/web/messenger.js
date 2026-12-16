(() => {
  'use strict';
  const strings = {
    contacts: ['Контакты', 'Contacts'], calls: ['Вызовы', 'Calls'], keypad: ['Набор', 'Keypad'],
    messages: ['Сообщения', 'Messages'], add: ['Добавить', 'Add'], own: ['Мой номер', 'My number'],
    unreadMessages: ['Непрочитанные сообщения', 'Unread messages'],
    missedCalls: ['Пропущенные вызовы', 'Missed calls'],
    search: ['Имя или номер', 'Name or number'], copy: ['Скопировать номер', 'Copy number'],
    copied: ['Номер скопирован', 'Number copied'], back: ['Назад', 'Back'],
    noContacts: ['Пока нет контактов', 'No contacts yet'],
    addHint: ['Сохраните номер игрока, чтобы быстрее найти его.', 'Save a player number to find them quickly.'],
    noMatches: ['Ничего не найдено', 'No matches'], noChats: ['Пока нет диалогов', 'No conversations yet'],
    chatHint: ['Выберите контакт или введите номер игрока.', 'Choose a contact or enter a player number.'],
    newChat: ['Новое сообщение', 'New message'], contact: ['Контакт', 'Contact'], details: ['Сведения', 'Details'],
    write: ['Написать', 'Message'], openChat: ['Открыть чат', 'Open chat'],
    emptyChat: ['Начните переписку', 'Start the conversation'], message: ['Сообщение', 'Message'],
    send: ['Отправить', 'Send'], name: ['Имя', 'Name'], number: ['Номер телефона', 'Phone number'],
    reply: ['Ответить на сообщение', 'Reply to message'], replyTo: ['Ответ для', 'Reply to'],
    cancelReply: ['Отменить ответ', 'Cancel reply'], you: ['Вы', 'You'],
    quoteJump: ['Перейти к сообщению', 'Go to message'],
    reply_missing: ['Исходное сообщение больше недоступно', 'The original message is no longer available'],
    quoteOutside: ['Исходное сообщение за пределами последних сообщений', 'The original message is outside the recent history'],
    replies_unavailable: ['Для ответа на сообщение нужна новая версия Messenger на сервере', 'The server needs an updated Messenger for replies'],
    newContact: ['Новый контакт', 'New contact'], edit: ['Изменить имя', 'Edit name'],
    save: ['Сохранить', 'Save'], saveContact: ['В контакты', 'Add to contacts'],
    savedContact: ['Открыть контакт', 'Open contact'], delete: ['Удалить контакт', 'Delete contact'],
    deleteTitle: ['Удалить контакт?', 'Delete contact?'],
    deleteHint: ['В переписке останется номер игрока.', 'The conversation stays under the player number.'],
    cancel: ['Отмена', 'Cancel'], to: ['Кому', 'To'],
    call: ['Позвонить', 'Call'], noCalls: ['Пока нет вызовов', 'No recent calls'],
    voice_required: ['Звонки недоступны', 'Calls unavailable'],
    voiceHint: ['Для звонков нужна актуальная версия Messenger у обоих игроков и на сервере.',
      'Calls need the current Messenger on the server and on both clients.'],
    mic: ['Микрофон', 'Microphone'], speaker: ['Громкая связь', 'Speaker'],
    devices: ['Устройства звука', 'Audio devices'], regularOutput: ['Обычный вывод', 'Call output'],
    defaultDevice: ['По умолчанию', 'System default'], sameOutput: ['Обычный вывод, громче', 'Call output at full volume'],
    openingDevices: ['Загружаю устройства…', 'Loading audio devices…'],
    audio_devices_error: ['Не удалось открыть список устройств', 'Could not load audio devices'],
    call_declined: ['Отклонён', 'Declined'], call_cancelled: ['Отменён', 'Cancelled'],
    call_missed: ['Пропущен', 'Missed'], call_ended: ['Завершён', 'Ended'],
    call_offline: ['Абонент недоступен', 'Callee unavailable'],
    call_busy: ['Линия занята', 'Line is busy'],
    call_voice_required: ['Голосовой чат недоступен у собеседника', 'The other player cannot use voice chat'],
    call_in_voice_group: ['Сначала выйдите из голосовой группы', 'Leave your voice group first'],
    clear: ['Очистить номер', 'Clear number'], erase: ['Стереть цифру', 'Delete digit'],
    timeout: ['Сервер не ответил', 'The server did not respond'],
    unavailable: ['На сервере нужен Slate Messenger этой версии', 'The server needs this version of Slate Messenger'],
    invalid_number: ['Введите семь цифр номера', 'Enter a seven-digit phone number'],
    unknown_number: ['На сервере нет такого номера', 'Number not registered on this server'],
    self: ['Это ваш номер', 'This is your number'], invalid_name: ['Введите имя до 32 символов', 'Enter a name of up to 32 characters'],
    exists: ['Контакт с таким номером уже есть', 'This contact already exists'],
    too_many_contacts: ['Список контактов заполнен', 'The contact list is full'],
    invalid_message: ['Введите сообщение до 400 символов', 'Enter a message of up to 400 characters'],
    too_fast: ['Подождите и повторите', 'Wait a moment and try again'], busy: ['Подождите и повторите', 'Wait a moment and try again'],
    numbers_exhausted: ['На сервере закончились номера', 'No phone numbers left on this server'],
    gallery: ['Галерея', 'Gallery'], addPhoto: ['Добавить фото', 'Add photo'],
    emptyGallery: ['В галерее пока пусто', 'Your gallery is empty'],
    galleryHint: ['Снимки и рисунки из Pocket Slate появятся здесь.', 'Photos and drawings from Pocket Slate will appear here.'],
    morePhotos: ['Ещё фото', 'More photos'], photo: ['Фото', 'Photo'], drawing: ['Рисунок', 'Drawing'],
    photoCaption: ['Подпись к фото', 'Photo caption'], attach: ['Прикрепить', 'Attach'],
    openPhoto: ['Открыть фото', 'Open photo'], removePhoto: ['Убрать фото', 'Remove photo'],
    photoAttached: ['Фото прикреплено', 'Photo attached'],
    gallery_error: ['Не удалось открыть галерею', 'Could not open the gallery'],
    invalid_photo: ['Не удалось прочитать фото', 'Could not read the photo'],
    photo_missing: ['Фото больше недоступно', 'The photo is no longer available'],
    select_photo_again: ['Выберите фото ещё раз', 'Select the photo again'],
    invalid_request: ['Не удалось выполнить действие', 'Unable to complete the action']
  };
  const doc = document.documentElement;
  const app = document.querySelector('#app');
  const header = document.querySelector('#head');
  const body = document.querySelector('#body');
  const footer = document.querySelector('#foot');
  const status = document.querySelector('#status');
  let language = 1, mode = 'phone', page = 'contacts', peer = 0;
  let snapshot = null, visiting = true, requesting = false, lookup = '';
  let dial = '', draft = '', contactDraft = {name: '', number: '', edit: false};
  let history = [], statusTimer = 0, composeNumber = '', bodyStick = true;
  const drafts = new Map();
  const replies = new Map();
  const attachments = new Map(), photoCache = new Map();
  const threadCache = new Map();
  let openingThread = null, renderedRows = new Map();
  let callState = null, recentCalls = [];
  let noticeState = null, unreadByPeer = new Map(), unreadTotal = 0;
  const seenNotices = new Map();
  let deviceChoices = null, deviceKind = '';
  let photosEnabled = false, repliesEnabled = false, photoView = null;
  let gallery = null, galleryRequest = null, galleryScroll = 0;
  let photoQueue = Promise.resolve();
  let reading = null;
  const embedded = window.slateMessengerEmbedded === true;
  let active = !embedded;
  const tr = key => (strings[key] || strings.invalid_request)[language];
  const clean = value => String(value).replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'})[char]);
  const icon = name => '<i class="g-' + name + '" aria-hidden="true"></i>';
  const badge = (count, label) => count>0?'<span class="notice-badge" title="'+clean(tr(label)+' '+count)+'" aria-label="'+
    clean(tr(label)+' '+count)+'">'+(count>99?'99+':count)+'</span>':'';
  const prefix = () => snapshot?.prefix || '999';
  const groupedLocal = digits => [digits.slice(0,3),digits.slice(3,5),digits.slice(5,7)].filter(Boolean).join(' ');
  const format = number => {
    const digits = String(number).padStart(7,'0');
    return '+'+prefix()+' '+groupedLocal(digits);
  };
  function parse(value) {
    let compact = value.trim().replace(/[ -]/g,'');
    if (compact.startsWith('+'+prefix())) compact = compact.slice(4);
    if (!/^[0-9]{7}$/.test(compact)) return 0;
    return Number(compact);
  }
  const contacts = () => snapshot?.contacts || [];
  const contact = number => contacts().find(entry => entry.number === number);
  const titleOf = number => contact(number)?.name || format(number);
  const appRoot = () => mode === 'messages' ? 'inbox' : 'contacts';
  const validPhoto = id => typeof id === 'string' && /^[a-f0-9-]{36}$/.test(id);
  const photoSource = src => typeof src === 'string' && /^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(src) ? src : '';
  const picture = (src, alt = '') => '<img src="'+photoSource(src)+'" alt="'+clean(alt)+'" draggable="false">';

  async function decodePhoto(src, alt = '') {
    const url = photoSource(src);
    if (!url) return null;
    const image = new Image();
    image.alt = alt;
    image.draggable = false;
    image.src = url;
    try { await image.decode(); } catch { return null; }
    return image;
  }

  function button(action, content, options = {}) {
    const {className = '', label = '', target = '', disabled = false, pressed, toggle} = options;
    return '<button type="button" class="'+className+'" data-do="'+action+'"'+
      (target !== ''?' data-peer="'+target+'"':'')+
      (label?' aria-label="'+clean(label)+'" title="'+clean(label)+'"':'')+
      (typeof pressed === 'boolean'?' aria-current="'+(pressed?'page':'false')+'"':'')+
      (typeof toggle === 'boolean'?' aria-pressed="'+toggle+'"':'')+
      (disabled?' disabled':'')+'>'+content+'</button>';
  }
  const tool = (action, name, key, target = '') => button(action,icon(name),{className:'icon-button',label:tr(key),target});
  const actionButton = (action, key, name, className = 'primary full', target = '') =>
      button(action,(name?icon(name):'')+clean(tr(key)),{className,target});
  const col = (top, sub) => '<span class="col grow"><strong class="cut">'+clean(top)+'</strong><small class="cut">'+clean(sub)+'</small></span>';
  const avatar = number => {
    const alias = contact(number)?.name;
    return '<span class="avatar" aria-hidden="true">'+(alias?clean(Array.from(alias)[0].toLocaleUpperCase()):icon('user-round'))+'</span>';
  };
  const next = () => icon('chevron-right');
  const label = (name, value, options = {}) => '<input autocomplete="off" name="'+name+'" value="'+clean(value)+'"'+
    ' aria-label="'+clean(options.label)+'"'+(options.placeholder?' placeholder="'+clean(options.placeholder)+'"':'')+
    (options.numeric?' inputmode="tel"':'')+(options.readonly?' readonly':'')+
    (options.maxlength?' maxlength="'+options.maxlength+'"':'')+'>';
  const field = (name, value, options, pic = '') => '<div class="field">'+(pic?icon(pic):'')+label(name,value,options)+'</div>';
  const numberField = () => '+'+prefix()+' ___ __ __';

  function move(nextPage, target = 0, keepBack = true, refreshView = true) {
    if (keepBack) history.push({page,peer,lookup});
    openingThread=null;
    page = nextPage;
    peer = target;
    lookup = '';
    showStatus('',false);
    body.scrollTop = 0;
    bodyStick = true;
    draw();
    if (refreshView && (nextPage === 'thread' || nextPage === 'inbox')) refresh();
  }

  function goBack() {
    if (requesting && visiting === false) return;
    openingThread=null;
    if (!history.length) { bridge('close'); return; }
    const before = history.pop();
    page = before.page;
    peer = before.peer;
    lookup = before.lookup;
    showStatus('',false);
    draw();
    if (page === 'thread' || page === 'inbox') refresh();
  }

  function frame(title, action = '', custom = '') {
    const audioSettings = page==='audioSettings' || page==='devicePicker';
    body.classList.toggle('thread-scroll',page==='thread');
    if (page!=='thread' && renderedRows.size) {
      visiblePhotos.disconnect();
      renderedRows.clear();
    }
    app.toggleAttribute('data-call-settings',audioSettings);
    if (embedded) window.frameElement?.toggleAttribute('data-call-settings',audioSettings);
    header.innerHTML = tool('back','chevron-left','back') +
      (custom || '<h1 class="cut">'+clean(title)+'</h1>') + action;
  }

  function tabs() {
    const all = [['calls','phone-incoming','calls'],['contacts','contact','contacts'],['keypad','grip','keypad']];
    return '<nav class="phone-tabs" aria-label="'+clean(tr('contacts'))+'">'+
      all.map(([id, pic, key]) => button('tab',icon(pic)+clean(tr(key))+
        (id==='calls'?badge(noticeState?.missed,'missedCalls'):''),
        {className:(page===id?'current ':'')+(id==='calls'&&activeCall()?'call-indicator':''),
          target:id,pressed:page===id})).join('')+'</nav>';
  }

  function empty(pic, headline, hint, action = '') {
    return '<div class="empty">'+icon(pic)+'<strong>'+clean(tr(headline))+'</strong>'+
      (hint?'<small>'+clean(tr(hint))+'</small>':'')+action+'</div>';
  }

  function entry(number, subtitle, action, unread = 0) {
    return button(action,avatar(number)+col(titleOf(number),subtitle)+(badge(unread,'unreadMessages')||next()),
      {className:'linkrow'+(unread?' unread-row':''),target:number});
  }

  function contactRows() {
    const filter = lookup.trim().toLocaleLowerCase();
    const digits = filter.replace(/\D/g,'');
    const entries = contacts().filter(entry => !filter || entry.name.toLocaleLowerCase().includes(filter)
      || digits && (prefix()+String(entry.number).padStart(7,'0')).includes(digits));
    return entries.length?entries.map(entryData=>entry(entryData.number,format(entryData.number),'contact')).join('')
      : filter?empty('search','noMatches',''):'';
  }

  function drawContacts() {
    frame(tr('contacts'),actionButton('add','add','plus','ghost'));
    const number = snapshot?.ownNumber;
    body.innerHTML = field('search',lookup,{label:tr('search'),placeholder:tr('search')},'search') +
      (number?'<div class="mine-number flex">'+icon('smartphone')+col(tr('own'),format(number))+tool('copy','copy','copy',number)+'</div>':'')+
      '<div id="rows">'+contactRows()+'</div>'+
      (snapshot && !contacts().length ? empty('contact','noContacts','addHint') : '');
    footer.innerHTML = tabs();
  }

  function drawDial() {
    frame(tr('keypad'));
    const keys=['1','2','3','4','5','6','7','8','9','clear','0','erase'];
    body.innerHTML = '<div class="dial-view"><div class="readout"><label class="dial-number">'+
      '<span class="dial-prefix">+'+clean(prefix())+'</span>'+
      label('dial',groupedLocal(dial),{label:tr('number')+' +'+prefix(),placeholder:'___ __ __',numeric:true,maxlength:24})+
      '</label>'+
      '<small id="dial-name"></small></div><div class="keypad">'+
      keys.map(k=>k==='clear'?button('clear','C',{className:'clear',label:tr('clear')})
        :k==='erase'?button('erase',icon('delete'),{className:'backspace',label:tr('erase')})
        :button('digit',k,{target:k})).join('')+
      '</div><div class="dial-actions">'+actionButton('dialCall','call','phone-incoming','primary')+
      actionButton('dialChat','openChat','message-circle',callState?.ready?'ghost':'primary')+
      actionButton('dialSave','saveContact','plus','ghost')+'</div></div>';
    footer.innerHTML = tabs();
    updateDial();
  }

  function updateDial() {
    const target = parse(dial);
    const usable = !!target && target !== snapshot?.ownNumber;
    const alias = contact(target);
    body.querySelector('#dial-name').textContent = target===snapshot?.ownNumber ? tr('own') : alias?.name || '';
    for (const action of ['dialCall','dialChat','dialSave']) body.querySelector('[data-do="'+action+'"]').disabled = !usable;
    body.querySelector('[data-do="dialCall"]').hidden = !callState?.ready;
    body.querySelector('[data-do="dialSave"]').innerHTML=icon(alias?'contact':'plus')+clean(tr(alias?'savedContact':'saveContact'));
  }

  function setDial(input, digits, cursor = digits.length) {
    dial = digits.slice(0,7);
    input.value = groupedLocal(dial);
    let position = 0;
    for (let remaining = cursor; remaining > 0 && position < input.value.length;) {
      if (input.value[position++] !== ' ') remaining--;
    }
    input.setSelectionRange(position,position);
    updateDial();
  }

  function readDial(input) {
    let raw = input.value.trimStart();
    let cursor = (input.value.slice(0,input.selectionStart).match(/[0-9]/g)||[]).length;
    if (raw.startsWith('+')) {
      if (!raw.startsWith('+'+prefix())) {
        setDial(input,dial);
        showStatus('invalid_number');
        return;
      }
      raw = raw.slice(4);
      cursor = Math.max(0,cursor-3);
    }
    setDial(input,raw.replace(/[^0-9]/g,''),cursor);
  }

  function pasteFullDialNumber(input, pasted) {
    if (input.name !== 'dial' || !pasted.trimStart().startsWith('+')) return false;
    const number = parse(pasted);
    if (number) {
      setDial(input,String(number).padStart(7,'0'));
      showStatus('',false);
    } else showStatus('invalid_number');
    return true;
  }

  function drawProfile() {
    const saved = contact(peer);
    frame(tr(mode === 'messages' ? 'details' : 'contact'));
    body.innerHTML='<div class="profile">'+avatar(peer)+'<h2>'+clean(titleOf(peer))+'</h2>'+
      button('copy','<span class="digits">'+clean(format(peer))+'</span>'+icon('copy'),
        {className:'secondary',target:peer,label:tr('copy')})+'</div>'+
      '<div class="shortcuts">'+actionButton('thread','write','message-circle','secondary',peer)+
      actionButton(saved?'edit':'addPeer',saved?'edit':'saveContact',saved?'square-pen':'plus','secondary',peer)+'</div>';
    if (mode==='phone' && callState?.ready) {
      body.insertAdjacentHTML('beforeend',actionButton('callNumber','call','phone-incoming','primary full profile-call',peer));
    }
    footer.innerHTML=saved?actionButton('deletePrompt','delete','x','danger full secondary'):'';
  }

  function drawEditor() {
    frame(tr(contactDraft.edit?'edit':'newContact'));
    body.innerHTML = '<form class="form"><label>'+clean(tr('name'))+
      field('alias',contactDraft.name,{label:tr('name'),placeholder:tr('name'),maxlength:32})+'</label>'+
      '<label>'+clean(tr('number'))+field('number',contactDraft.number,
        {label:tr('number'),placeholder:numberField(),readonly:contactDraft.edit,numeric:true,maxlength:24})+'</label></form>';
    footer.innerHTML=actionButton('save','save','contact');
  }

  function drawDelete() {
    frame(tr('deleteTitle'));
    body.innerHTML='<div class="mine-number flex">'+avatar(peer)+col(titleOf(peer),format(peer))+'</div>'+
      '<div class="empty">'+clean(tr('deleteHint'))+'</div>';
    footer.innerHTML='<div class="stack">'+actionButton('delete','delete','x','primary danger filled')+
      actionButton('back','cancel',null,'secondary')+'</div>';
  }

  function inboxRows() {
    const filter = lookup.toLocaleLowerCase().trim();
    const digits = filter.replace(/\D/g,'');
    const list = (snapshot?.threads||[]).filter(row => !filter || titleOf(row.number).toLocaleLowerCase().includes(filter)
      || digits && (prefix()+String(row.number).padStart(7,'0')).includes(digits));
    return list.length?list.map(row=>entry(row.number,row.preview || (row.photo ? tr('photo') : ''),'thread',unreadByPeer.get(row.number))).join('')
      :filter?empty('search','noMatches',''):'';
  }

  function drawInbox() {
    frame(tr('messages'),tool('newChat','square-pen','newChat'),
      '<h1 class="inbox-heading"><span class="cut">'+clean(tr('messages'))+
      '</span><span id="inbox-count">'+badge(unreadTotal,'unreadMessages')+'</span></h1>');
    body.innerHTML=field('search',lookup,{label:tr('search'),placeholder:tr('search')},'search')+
      '<div id="rows">'+inboxRows()+'</div>'+
      (snapshot && !snapshot.threads.length?empty('message-circle','noChats','chatHint',
        actionButton('newChat','newChat','square-pen','secondary')):'');
    footer.innerHTML='';
  }

  function drawRecipient() {
    frame(tr('newChat'));
    body.innerHTML='<div class="form"><label>'+clean(tr('to'))+field('recipient',composeNumber,
      {label:tr('number'),placeholder:numberField(),numeric:true,maxlength:24},'search')+'</label></div>'+
      contacts().map(entryData=>entry(entryData.number,format(entryData.number),'thread')).join('');
    footer.innerHTML=actionButton('openNumber','openChat','message-circle');
  }

  function threadState(number) {
    return snapshot?.thread===number ? snapshot : threadCache.get(number);
  }

  function threadContent(number) {
    const state=threadState(number);
    return JSON.stringify([state?.reachable,state?.lines,snapshot?.contacts]);
  }

  function messageRow(line) {
    const photo = validPhoto(line.photo);
    const time = '<small class="time">'+clean(new Date(line.timestamp).toLocaleTimeString(
      language?'en-GB':'ru-RU',{hour:'2-digit',minute:'2-digit'}))+(line.outgoing?icon('check-check'):'')+'</small>';
    const photoOnly = photo && !line.text;
    const media = photo ? '<div class="media-preview">'+button('viewPhoto','<span>'+clean(tr('photo'))+'</span>',
      {className:'message-photo',label:tr('openPhoto'),target:line.photo})+(photoOnly?time:'')+'</div>' : '';
    const text = photoOnly ? '' : '<span class="bubble-text">'+clean(line.text)+time+'</span>';
    const identifiable=repliesEnabled && validPhoto(line.id);
    const reply=identifiable?button('reply','<span aria-hidden="true">↶</span>',
      {className:'message-reply',label:tr('reply'),target:line.id}):'';
    const quote=line.reply && validPhoto(line.reply.id)?button('quoteJump',quoteText(line.reply),
      {className:'message-quote',label:tr('quoteJump')+' · '+quoteAuthor(line.reply),target:line.reply.id}):'';
    return '<div class="message-row'+(line.outgoing?' outgoing':'')+'"'+(identifiable?' data-message-id="'+line.id+'"':'')+
      '><div class="bubble'+(line.outgoing?' mine':'')+(photo?' media':'')+'">'+quote+media+
      text+'</div>'+reply+'</div>';
  }

  const quoteAuthor = quote => quote.author===snapshot?.ownNumber ? tr('you') : titleOf(quote.author);
  const quoteText = quote => '<strong class="cut">'+clean(quoteAuthor(quote))+'</strong><span class="cut">'+
    clean(quote.preview || (quote.photo ? tr('photo') : ''))+'</span>';

  function chooseReply(id) {
    if (!repliesEnabled || !validPhoto(id)) return;
    const line=threadState(peer)?.lines.find(item=>item.id===id);
    if (!line) return;
    replies.set(peer,{id,author:line.outgoing?snapshot.ownNumber:peer,preview:line.text,photo:!!line.photo});
    drawComposer();
    footer.querySelector('[name=entry]').focus();
  }

  function photoResource(id) {
    if (photoCache.has(id)) return photoCache.get(id);
    const pending = photoQueue.then(() => bridge('getPhoto',{photo:id}));
    photoQueue = pending.then(() => new Promise(resolve => setTimeout(resolve,85)));
    const resource={reply:pending,image:null};
    resource.decoding=pending.then(reply=>decodePhoto(reply.src,tr('photo'))).then(image=>{
      resource.image=image;
      return image;
    });
    photoCache.set(id,resource);
    if (photoCache.size > 64) photoCache.delete(photoCache.keys().next().value);
    pending.then(reply => {
      if (reply.error && reply.error!=='photo_missing' && photoCache.get(id)===resource) photoCache.delete(id);
    });
    return resource;
  }

  async function prepareThreadPhotos(number) {
    const recent=threadState(number)?.lines.slice(-8).reverse() ?? [];
    const ids=[...new Set(recent.map(line=>line.photo).filter(validPhoto))].slice(0,3);
    const pending=ids.map(photoResource).filter(resource=>!resource.image);
    if (!pending.length) return;
    let timer;
    try {
      await Promise.race([
        Promise.all(pending.map(resource=>resource.decoding)),
        new Promise(resolve=>{ timer=setTimeout(resolve,250); })
      ]);
    } finally { clearTimeout(timer); }
  }

  function drawMessagePhoto(target, image) {
    const ratio=Math.max(.65,Math.min(2.4,image.naturalWidth/image.naturalHeight));
    target.closest('.bubble').style.setProperty('--photo-ratio',ratio);
    target.replaceChildren(image.isConnected?image.cloneNode():image);
  }

  const visiblePhotos = new IntersectionObserver(entries => {
    for (const {target,isIntersecting} of entries) {
      if (!isIntersecting) continue;
      visiblePhotos.unobserve(target);
      const resource=photoResource(target.dataset.peer);
      resource.reply.then(async reply => {
        if (!target.isConnected) return;
        if (!photoSource(reply.src)) {
          if (reply.error==='photo_missing') target.textContent=tr('photo_missing');
          return;
        }
        const image=await resource.decoding;
        if (!target.isConnected) return;
        if (!image) { target.textContent=tr('invalid_photo'); return; }
        const anchor=threadAnchor();
        drawMessagePhoto(target,image);
        restoreThreadAnchor(anchor);
      });
    }
  },{root:body,rootMargin:'60px'});

  function threadAnchor() {
    if (bodyStick) return null;
    const top=body.getBoundingClientRect().top;
    const first=Array.from(body.querySelectorAll('[data-message-id]')).find(row=>row.getBoundingClientRect().bottom>top);
    return {scroll:body.scrollTop,id:first?.dataset.messageId,top:first?.getBoundingClientRect().top};
  }

  function restoreThreadAnchor(anchor) {
    if (!anchor) return;
    body.scrollTop=anchor.scroll;
    const row=anchor.id && body.querySelector('[data-message-id="'+anchor.id+'"]');
    if (row) body.scrollTop+=row.getBoundingClientRect().top-anchor.top;
  }

  function drawLines() {
    const content=body.querySelector('#conversation');
    const anchor=threadAnchor();
    const state=threadState(peer);
    const nextRows=new Map();
    const repetitions=new Map();
    const template=document.createElement('template');
    if (state?.reachable) {
      for (const line of state.lines) {
        const base=validPhoto(line.id)?line.id:JSON.stringify([line.timestamp,line.outgoing,line.photo,line.text]);
        const occurrence=repetitions.get(base)||0;
        repetitions.set(base,occurrence+1);
        const key=base+':'+occurrence;
        const signature=JSON.stringify([line,repliesEnabled,language,line.reply&&quoteAuthor(line.reply)]);
        const previous=renderedRows.get(key);
        if (previous?.signature===signature) {
          nextRows.set(key,previous);
          continue;
        }
        template.innerHTML=messageRow(line);
        const node=template.content.firstElementChild;
        const photo=node.querySelector('.message-photo');
        const image=photo && photoCache.get(photo.dataset.peer)?.image;
        if (image) drawMessagePhoto(photo,image);
        nextRows.set(key,{node,signature,pendingPhoto:image?null:photo});
      }
    }
    for (const [key,row] of renderedRows) {
      if (nextRows.get(key)===row) continue;
      if (row.pendingPhoto) visiblePhotos.unobserve(row.pendingPhoto);
      row.node.remove();
    }
    if (nextRows.size) {
      content.querySelector('.empty')?.remove();
      let following=content.firstElementChild;
      for (const [key,row] of nextRows) {
        if (row.node!==following) content.insertBefore(row.node,following);
        following=row.node.nextElementSibling;
        if (row.pendingPhoto && renderedRows.get(key)!==row) {
          visiblePhotos.observe(row.pendingPhoto);
        }
      }
    } else {
      content.innerHTML=!state?'':state.reachable?empty('message-circle','emptyChat',''):
        empty('phone-incoming','unknown_number','');
    }
    renderedRows=nextRows;
    if (bodyStick) {
      // The reversed viewport starts at the end. Message rows still run oldest to newest.
      body.scrollTop=0;
      acknowledgeThread();
    } else restoreThreadAnchor(anchor);
  }

  function drawComposer() {
    const photo=attachments.get(peer);
    const quote=repliesEnabled && replies.get(peer);
    const attachment=photo?'<div class="attachment">'+picture(photo.src)+
      '<span class="grow">'+clean(tr('photoAttached'))+'</span>'+tool('removePhoto','x','removePhoto')+'</div>':'';
    const caption=photo?tr('photoCaption'):tr('message');
    const reply=quote?'<div class="reply-draft"><div class="message-quote grow">'+quoteText(quote)+'</div>'+
      tool('cancelReply','x','cancelReply')+'</div>':'';
    footer.innerHTML=reply+attachment+'<form class="composer">'+(photosEnabled?tool('openGallery','plus','addPhoto'):'')+
      label('entry',draft,{label:caption,placeholder:caption,maxlength:400})+
      button('send',icon('arrow-up'),{className:'primary icon-button',label:tr('send')})+'</form>';
  }

  function drawThread() {
    const name=titleOf(peer);
    const detail=button('contact',avatar(peer)+col(name,format(peer)),
      {className:'peer-head flex grow',label:tr('details'),target:peer});
    frame(name,tool('copy','copy','copy',peer),detail);
    visiblePhotos.disconnect();
    renderedRows=new Map();
    body.innerHTML='<div id="conversation" class="conversation"></div>';
    drawComposer();
    bodyStick=true;
    drawLines();
    if (photosEnabled) prepareGallery();
  }

  function galleryTiles(items) {
    const rows=document.createDocumentFragment();
    const template=document.createElement('template');
    for (const item of items) {
      const date=new Date(item.taken).toLocaleDateString(doc.lang,{month:'short',day:'numeric'});
      const type=tr(item.drawing?'drawing':'photo');
      template.innerHTML=button('previewPhoto','<small>'+clean(date)+'</small>',
        {className:'gallery-item',label:type+' '+date,target:item.id});
      const tile=template.content.firstElementChild;
      tile.prepend(item.image);
      rows.append(tile);
    }
    return rows;
  }

  function drawGallery() {
    frame(tr('gallery'));
    body.innerHTML='<div class="gallery-grid"></div>'+
      (gallery.items.length?'':empty('message-circle','emptyGallery','galleryHint'));
    body.firstElementChild.append(galleryTiles(gallery.items));
    footer.innerHTML=gallery.next?button('morePhotos',clean(tr('morePhotos')),{className:'secondary full'}):'';
    body.scrollTop=galleryScroll;
  }

  function drawPhoto() {
    frame(tr(photoView.drawing?'drawing':'photo'));
    body.innerHTML='<div class="photo-view"></div>';
    body.firstElementChild.append(photoView.image);
    footer.innerHTML=page==='pickPhoto'?actionButton('attachPhoto','attach','plus'):'';
  }

  async function readGallery(offset) {
    const reply=await bridge('gallery',{offset});
    if (!Array.isArray(reply?.photos)) return {error:reply?.error||'gallery_error'};
    const decoded=await Promise.all(reply.photos.filter(item=>validPhoto(item.id)).map(async item=>{
      const image=await decodePhoto(item.src);
      return image?{...item,image}:null;
    }));
    return {items:decoded.filter(Boolean),next:reply.next};
  }

  function prepareGallery() {
    if (gallery) return Promise.resolve(gallery);
    if (!galleryRequest) {
      galleryRequest=readGallery(0).then(result=>{
        if (!result.error) gallery=result;
        return result;
      }).finally(()=>{galleryRequest=null});
    }
    return galleryRequest;
  }

  async function openGallery(trigger) {
    trigger.setAttribute('aria-busy','true');
    const result=await prepareGallery();
    if (!trigger.isConnected) return;
    trigger.removeAttribute('aria-busy');
    if (result.error) { showStatus(result.error); return; }
    galleryScroll=0;
    move('gallery',peer);
  }

  async function morePhotos(trigger) {
    trigger.setAttribute('aria-busy','true');
    const next=await readGallery(gallery.next);
    if (!trigger.isConnected) return;
    trigger.removeAttribute('aria-busy');
    if (next.error) { showStatus(next.error); return; }
    gallery.items.push(...next.items);
    gallery.next=next.next;
    body.querySelector('.gallery-grid').append(galleryTiles(next.items));
    if (next.items.length) body.querySelector('.empty')?.remove();
    if (!gallery.next) trigger.remove();
  }

  async function openPhoto(trigger, id, selecting) {
    if (!validPhoto(id)) return;
    trigger.setAttribute('aria-busy','true');
    const resource=selecting?null:photoResource(id);
    const reply=resource?await resource.reply:await bridge('selectPhoto',{photo:id});
    const image=resource?await resource.decoding:await decodePhoto(reply?.src,tr('photo'));
    if (!trigger.isConnected) return;
    trigger.removeAttribute('aria-busy');
    if (!image) { showStatus(reply?.error||'invalid_photo'); return; }
    if (selecting) galleryScroll=body.scrollTop;
    photoView={id,src:reply.src,image,drawing:selecting && gallery.items.find(item=>item.id===id)?.drawing};
    move(selecting?'pickPhoto':'photo',peer);
  }

  function activeCall() {
    return callState?.phase==='RINGING' || callState?.phase==='CONNECTED';
  }

  function drawCalls() {
    frame(tr('calls'),callState?.ready?tool('audioSettings','call-devices','devices')+tool('tab','grip','keypad','keypad'):'');
    const history=(noticeState?.calls ?? recentCalls).map(call=>{
      const time=new Date(call.time).toLocaleTimeString(doc.lang,{hour:'2-digit',minute:'2-digit'});
      const direction=call.outgoing?'↗ ':'↙ ';
      return button('callNumber',avatar(call.peer)+col(titleOf(call.peer),direction+tr('call_'+call.phase.toLowerCase()))+
        '<small>'+clean(time)+'</small>',{className:'linkrow'+(call.unread?' unread-row':''),target:call.peer,disabled:!callState?.ready});
    }).join('');
    body.innerHTML=history||(callState?.ready?
      empty('phone-incoming','noCalls','',actionButton('tab','keypad','grip','secondary','keypad')):
      empty('phone-incoming','voice_required','voiceHint'));
    footer.innerHTML=tabs();
    if (!activeCall() && noticeState?.missed) acknowledge('callsSeen',0,noticeState.callThrough);
  }

  function acknowledge(action, target, through) {
    if (!through) return;
    const key=action+target;
    const previous=seenNotices.get(key);
    if (previous?.through===through && performance.now()-previous.time<2200) return;
    seenNotices.set(key,{through,time:performance.now()});
    bridge(action,{target,through});
  }

  function acknowledgeThread() {
    if (page==='thread' && bodyStick && snapshot?.thread===peer && unreadByPeer.has(peer)) {
      acknowledge('threadSeen',peer,snapshot.readThrough);
    }
  }

  function updateNotices(data) {
    if (!data || !Array.isArray(data.messages) || !Array.isArray(data.calls)) return;
    const old=noticeState;
    noticeState=data;
    unreadByPeer=new Map(data.messages.map(item=>[item.peer,item.count]));
    unreadTotal=data.messages.reduce((total,item)=>total+item.count,0);
    if (page==='inbox') {
      const count=header.querySelector('#inbox-count');
      if (count) count.innerHTML=badge(unreadTotal,'unreadMessages');
      const rows=body.querySelector('#rows');
      if (rows) {
        const updated=inboxRows();
        if (rows.innerHTML!==updated) {
          const focused=rows.contains(document.activeElement)?document.activeElement.dataset.peer:null;
          rows.innerHTML=updated;
          if (focused) rows.querySelector('[data-peer="'+Number(focused)+'"]')?.focus({preventScroll:true});
        }
      }
    } else if (page==='calls' && !activeCall()) {
      if (!old || old.callThrough!==data.callThrough || old.missed!==data.missed) drawCalls();
    } else if ((page==='contacts' || page==='keypad') && old?.missed!==data.missed) {
      footer.innerHTML=tabs();
    }
  }

  function updateCall(data, live) {
    if (!Array.isArray(data.recent)) return;
    const previous=callState;
    const previousRecent=recentCalls[0]?.call;
    callState=data.current;
    recentCalls=data.recent;
    const changed=previous?.phase!==callState?.phase || previous?.call!==callState?.call
      || previous?.ready!==callState?.ready || previousRecent!==recentCalls[0]?.call;
    if (page==='calls') {
      if (changed) drawCalls();
      const phase=callState?.phase;
      if (live && phase && phase!=='IDLE' && !activeCall() && !callState.call) {
        showStatus('call_'+phase.toLowerCase());
      }
    } else if (changed && (page==='contacts' || page==='keypad')) {
      footer.innerHTML=tabs();
      if (page==='keypad' && !!previous?.ready!==!!callState?.ready) {
        body.querySelector('[data-do="dialChat"]').className=callState?.ready?'ghost':'primary';
        updateDial();
      }
    }
  }

  const deviceFields={
    MICROPHONE:{key:'microphone',title:'mic',fallback:'defaultDevice'},
    OUTPUT:{key:'output',title:'regularOutput',fallback:'defaultDevice'},
    SPEAKER:{key:'speaker',title:'speaker',fallback:'sameOutput'}
  };

  function deviceOptions(kind) {
    const field=deviceFields[kind];
    const selected=deviceChoices.selected[field.key];
    const devices=kind==='MICROPHONE'?deviceChoices.microphones:deviceChoices.outputs;
    const values=[{id:'',label:tr(field.fallback)},...devices];
    if (selected && !values.some(device=>device.id===selected)) {
      values.push({id:selected,label:selected,unavailable:true});
    }
    return {selected,values};
  }

  function drawAudioSettings() {
    frame(tr('devices'));
    if (deviceChoices?.error) body.innerHTML='<p class="media-note">'+clean(tr(deviceChoices.error))+'</p>';
    else if (!deviceChoices) body.innerHTML='<p class="media-note">'+clean(tr('openingDevices'))+'</p>';
    else {
      body.innerHTML='<div class="audio-settings">'+Object.entries(deviceFields).map(([kind,field])=>{
        const {selected,values}=deviceOptions(kind);
        const current=values.find(device=>device.id===selected);
        return button('chooseAudioDevice',col(tr(field.title),current?.label||tr(field.fallback))+next(),
          {className:'linkrow',target:kind});
      }).join('')+'</div>';
    }
    footer.innerHTML='';
  }

  function drawDevicePicker() {
    frame(tr(deviceFields[deviceKind].title));
    const {selected,values}=deviceOptions(deviceKind);
    body.innerHTML=values.map((device,index)=>button('setAudioDevice',
      '<span class="grow cut">'+clean(device.label)+'</span>'+(device.id===selected?icon('check-check'):''),
      {className:'linkrow device-choice',target:index,disabled:!!device.unavailable,
        toggle:device.id===selected})).join('');
    footer.innerHTML='';
  }

  async function dialCall(target) {
    if (page!=='calls') move('calls',0);
    const reply=await bridge('dial',{target});
    if (reply.error) showStatus(reply.error);
  }

  function draw() {
    if (page==='contacts') drawContacts();
    else if (page==='keypad') drawDial();
    else if (page==='calls') drawCalls();
    else if (page==='audioSettings') drawAudioSettings();
    else if (page==='devicePicker') drawDevicePicker();
    else if (page==='profile') drawProfile();
    else if (page==='edit') drawEditor();
    else if (page==='remove') drawDelete();
    else if (page==='inbox') drawInbox();
    else if (page==='recipient') drawRecipient();
    else if (page==='thread') drawThread();
    else if (page==='gallery') drawGallery();
    else if (page==='pickPhoto' || page==='photo') drawPhoto();
  }

  function showStatus(key, isError = true) {
    clearTimeout(statusTimer);
    status.hidden = !key;
    status.classList.toggle('error', isError);
    status.textContent = key ? tr(key) : '';
    if (!isError && key) statusTimer = setTimeout(()=>{ status.hidden=true },2200);
  }

  function bridge(action, data = {}) {
    return new Promise(resolve => {
      const query=window.slateMessengerBridge ?? window.inlayQuery ?? window.retroConsoleQuery;
      if (!query) { resolve({error:'unavailable'}); return }
      query.call(window,{
        request:JSON.stringify({action,...data}),persistent:false,
        onSuccess:message=>{try {resolve(JSON.parse(message))}catch{resolve({error:'invalid_request'})}},
        onFailure:()=>resolve({error:'timeout'})
      });
    });
  }

  function receive(reply, silent = false) {
    if (reply.state) snapshot = reply.state;
    const error = reply.error || (reply.state?.result.toLowerCase() !== 'ok' ? reply.state?.result.toLowerCase() : '');
    if (!error && reply.state?.thread) {
      threadCache.delete(reply.state.thread);
      threadCache.set(reply.state.thread,reply.state);
      if (threadCache.size>12) threadCache.delete(threadCache.keys().next().value);
    }
    if (error && !silent) showStatus(error);
    else if (!error && !silent) showStatus('',false);
    return !error;
  }

  async function refresh() {
    if (requesting) return;
    const at = page, number = peer;
    const previous = snapshot;
    requesting=true;
    const before = at==='thread' ? threadContent(number) : at==='inbox' ? inboxRows() : '';
    try {
      reading=bridge('view',{target:at==='thread'?number:0});
      const reply=await reading;
      if (!receive(reply,!!snapshot) || at!==page || number!==peer) return;
      if (!previous) draw();
      else if (page==='contacts' && (snapshot.prefix!==previous.prefix || snapshot.ownNumber!==previous.ownNumber
          || JSON.stringify(snapshot.contacts)!==JSON.stringify(previous.contacts))) drawContacts();
      else if (page==='inbox' && Boolean(snapshot.threads.length)!==Boolean(previous.threads.length)) drawInbox();
      else if (page==='inbox') {
        const updated=inboxRows();
        if (updated!==before) body.querySelector('#rows').innerHTML=updated;
      }
      else if (page==='thread') {
        const updated=threadContent(number);
        if (updated!==before) drawLines();
        else acknowledgeThread();
      }
    } finally { requesting=false;reading=null }
  }

  function enterContact(number) {
    const saved=contact(number);
    contactDraft={name:saved?.name||'',number:number?format(number):'',edit:!!saved};
    move('edit',number);
    body.querySelector('[name=alias]')?.focus();
  }

  function selected(value) {
    let number=parse(value);
    if (!number || number===snapshot?.ownNumber) {
      showStatus(number?'self':'invalid_number');
      return 0;
    }
    return number;
  }

  async function openThread(number, trigger) {
    if (page==='thread' && peer===number) return;
    if (page==='profile' && history.at(-1)?.page==='thread' && history.at(-1).peer===number) {
      draft=drafts.get(number)||'';
      goBack();
      return;
    }
    const cached=threadState(number);
    const initialRequest=reading;
    const request={number};
    openingThread=request;
    trigger.setAttribute('aria-busy','true');
    try {
      if (!cached) {
        if (initialRequest) await initialRequest;
        if (openingThread!==request || !visiting) return;
        requesting=true;
        reading=bridge('view',{target:number});
        try {
          const reply=await reading;
          if (openingThread!==request || !receive(reply)) return;
        } finally { requesting=false;reading=null }
      }
      await prepareThreadPhotos(number);
      if (openingThread!==request || !visiting) return;
      draft=drafts.get(number)||'';
      move('thread',number,true,!!cached && !initialRequest);
      if (cached && initialRequest) initialRequest.then(()=>{if(page==='thread' && peer===number) refresh()});
    } finally {
      if (openingThread===request) openingThread=null;
      trigger.removeAttribute('aria-busy');
    }
  }

  async function apply(action, target, value, photo, replyTo) {
    if (requesting && !visiting) return false;
    visiting=false;
    try {
      if (reading) await reading;
      requesting=true;
      return receive(await bridge(action,{target,value,photo,replyTo}));
    } finally { requesting=false;visiting=true }
  }

  async function save() {
    const target=selected(contactDraft.number);
    if (!target) return;
    const alias=contactDraft.name.trim();
    if (!alias) { showStatus('invalid_name');return }
    if (!contactDraft.edit && contact(target)) { showStatus('exists');return }
    if (await apply('save',target,alias)) {
      if (history.at(-1)?.page==='profile') goBack(); else move('profile',target,false);
    }
  }

  async function send() {
    const value=draft.trim();
    const photo=attachments.get(peer);
    if (!value && !photo) return;
    const quote=repliesEnabled ? replies.get(peer) : undefined;
    if (await apply(photo?'sendPhoto':'send',peer,value,photo?.id,quote?.id)) {
      if (draft.trim()===value) {
        draft='';
        drafts.delete(peer);
      }
      attachments.delete(peer);
      replies.delete(peer);
      drawComposer();
      bodyStick=true;
      drawLines();
      footer.querySelector('[name=entry]').focus();
    }
  }

  document.addEventListener('click',async event=>{
    const pressed=event.target.closest('button[data-do]');
    if (!visiting || pressed?.disabled || pressed?.hasAttribute('aria-busy')) return;
    if (!pressed) {
      const line=event.target.closest('.bubble')?.parentElement;
      if (page==='thread' && line?.dataset.messageId && !String(window.getSelection())) chooseReply(line.dataset.messageId);
      return;
    }
    const action=pressed.dataset.do, raw=pressed.dataset.peer, target=Number(raw);
    switch(action) {
      case 'reply':chooseReply(raw);break;
      case 'cancelReply':
        replies.delete(peer);
        drawComposer();
        footer.querySelector('[name=entry]').focus();
        break;
      case 'quoteJump': {
        const row=validPhoto(raw) && body.querySelector('[data-message-id="'+raw+'"]');
        if (!row) { showStatus('quoteOutside',false); break; }
        row.scrollIntoView({block:'nearest'});
        row.classList.add('quoted-message');
        setTimeout(()=>row.classList.remove('quoted-message'),1100);
        break;
      }
      case 'back':goBack();break;
      case 'tab':
        if (page!==raw) {
          history=[];move(raw,0,false);
          if (raw==='calls') updateCall(await bridge('callStatus'),false);
        }
        break;
      case 'copy':
        if (receive(await bridge('copy',{target}))) showStatus('copied',false);
        break;
      case 'add':enterContact(0);break;
      case 'addPeer':
      case 'edit':enterContact(target);break;
      case 'contact':move('profile',target);break;
      case 'thread':await openThread(target,pressed);break;
      case 'deletePrompt':move('remove',peer);break;
      case 'delete':
        if (await apply('delete',peer,'')) { history.pop();goBack(); }
        break;
      case 'newChat':composeNumber='';move('recipient');break;
      case 'openNumber':{const number=selected(composeNumber);if(number)await openThread(number,pressed);break}
      case 'dialChat':{const number=selected(dial);if(number)await openThread(number,pressed);break}
      case 'dialCall':{const number=selected(dial);if(number)await dialCall(number);break}
      case 'callNumber':await dialCall(target);break;
      case 'audioSettings':{
        deviceChoices=null;
        move('audioSettings',peer);
        const reply=await bridge('audioDevices');
        if (page==='audioSettings') {
          deviceChoices=reply;
          drawAudioSettings();
        }
        break;
      }
      case 'chooseAudioDevice':
        if (deviceChoices?.selected && deviceFields[raw]) {
          deviceKind=raw;
          move('devicePicker',peer);
        }
        break;
      case 'setAudioDevice':{
        const device=deviceOptions(deviceKind).values[target];
        if (!device || device.unavailable) break;
        const kind=deviceKind;
        const reply=await bridge('audioDevice',{kind,device:device.id});
        if (reply.error) showStatus(reply.error);
        else {
          deviceChoices.selected[deviceFields[kind].key]=device.id;
          updateCall(reply,false);
          if (page==='devicePicker' && deviceKind===kind) goBack();
        }
        break;
      }
      case 'dialSave':{const number=selected(dial);if(number) { if(contact(number))move('profile',number);else enterContact(number); }break}
      case 'digit':
      case 'clear':
      case 'erase':{
        const input=body.querySelector('[name=dial]');
        if (action==='clear') setDial(input,'');
        if (action==='erase') setDial(input,dial.slice(0,-1));
        if (action==='digit' && dial.length<7) setDial(input,dial+raw);
        showStatus('',false);
        break;
      }
      case 'save':await save();break;
      case 'send':await send();break;
      case 'openGallery':await openGallery(pressed);break;
      case 'morePhotos':await morePhotos(pressed);break;
      case 'previewPhoto':await openPhoto(pressed,raw,true);break;
      case 'viewPhoto':await openPhoto(pressed,raw,false);break;
      case 'attachPhoto':
        attachments.set(peer,photoView);
        history.pop();
        goBack();
        footer.querySelector('[name=entry]')?.focus();
        break;
      case 'removePhoto':
        attachments.delete(peer);
        drawComposer();
        footer.querySelector('[name=entry]')?.focus();
        break;
    }
  });

  document.addEventListener('input',event=>{
    const {name,value}=event.target;
    if (name==='search') {
      lookup=value;
      body.querySelector('#rows').innerHTML=page==='contacts'?contactRows():inboxRows();
    } else if (name==='dial') {readDial(event.target)}
    else if (name==='alias') contactDraft.name=value;
    else if (name==='number') contactDraft.number=value;
    else if (name==='entry') {
      draft=value;
      drafts.set(peer,value);
    }
    else if (name==='recipient') composeNumber=value;
  });
  document.addEventListener('submit', event=>{
    event.preventDefault();
    if (page==='edit') save();
    if (page==='thread') send();
  });
  document.addEventListener('keydown',event=>{
    if (event.key!=='Enter' || event.isComposing || event.target.tagName!=='INPUT') return;
    event.preventDefault();
    const actions={recipient:'openNumber',dial:callState?.ready?'dialCall':'dialChat',entry:'send',number:'save',alias:'save'};
    const action=actions[event.target.name];
    if (action) document.querySelector('[data-do="'+action+'"]')?.click();
  });
  document.addEventListener('beforeinput',event=>{
    const input=event.target;
    if (input.name!=='dial' || input.selectionStart!==input.selectionEnd) return;
    const position=input.selectionStart;
    const backwards=event.inputType==='deleteContentBackward' && input.value[position-1]===' ';
    const forwards=event.inputType==='deleteContentForward' && input.value[position]===' ';
    if (!backwards && !forwards) return;
    event.preventDefault();
    const before=input.value.slice(0,position).replace(/[^0-9]/g,'').length;
    const removed=backwards?before-1:before;
    setDial(input,dial.slice(0,removed)+dial.slice(removed+1),removed);
  });
  document.addEventListener('paste',event=>{
    if (pasteFullDialNumber(event.target,event.clipboardData?.getData('text')||'')) event.preventDefault();
  });
  body.addEventListener('scroll',()=>{
    if (page!=='thread') return;
    bodyStick=body.scrollTop>-35;
    acknowledgeThread();
  });
  window.addEventListener('slate-scroll',event=>{
    const area=document.elementFromPoint(event.detail.x,event.detail.y);
    (area?.closest('.scroll')||body).scrollBy(0,event.detail.dy);
  });
  window.addEventListener('slate-select-all',()=>{
    const input=document.activeElement;
    if (input instanceof HTMLInputElement) input.select();
  });
  window.addEventListener('slate-call',event=>updateCall(event.detail,true));
  window.addEventListener('slate-notices',event=>updateNotices(event.detail));
  window.addEventListener('slate-paste',event=>{
    const input=document.activeElement;
    if (input?.tagName!=='INPUT' || input.readOnly) return;
    const paste=String(event.detail||'').replace(/[\r\n]/g,' ');
    if (pasteFullDialNumber(input,paste)) return;
    const capacity=input.maxLength<0?paste.length:input.maxLength-(input.value.length-(input.selectionEnd-input.selectionStart));
    input.setRangeText(paste.slice(0,Math.max(0,capacity)),input.selectionStart,input.selectionEnd,'end');
    input.dispatchEvent(new Event('input',{bubbles:true}));
  });

  function applyConfig(config) {
    language=config.locale?.startsWith('ru')?0:1;
    doc.lang=language?'en-US':'ru';
    const palette=config.palette;
    if (palette) {
      Object.entries({bg:'background',card:'card',subdued:'subdued',ink:'ink',muted:'muted',accent:'accent','accent-ink':'accentInk'})
        .forEach(([css,key])=>{if(/^#[0-9a-f]{6}$/.test(palette[key]))doc.style.setProperty('--'+css,palette[key])});
    }
    mode=config.mode;
    photosEnabled=config.photos===true;
    repliesEnabled=config.replies===true;
    updateNotices(config.notices);
    if (config.callStatus) updateCall(config.callStatus,false);
    if (config.state) snapshot=config.state;
  }

  async function syncNoticesAndCalls(config) {
    const initialNotices=await bridge('notices');
    if (!noticeState || noticeState===config.notices) updateNotices(initialNotices);
    if (mode==='phone') updateCall(await bridge('callStatus'),false);
  }

  window.addEventListener('slate-resume',({detail})=>{
    active=true;
    applyConfig(detail);
    draw();
    refresh();
    syncNoticesAndCalls(detail);
  });

  window.slateMessengerOpenEmbeddedThread = async (config, number) => {
    active=true;
    applyConfig(config);
    draw();
    await openThread(number, app);
    syncNoticesAndCalls(config);
  };

  async function start() {
    for (let attempts=0;attempts<60;attempts++) {
      if (window.slateMessengerBridge || window.inlayQuery || window.retroConsoleQuery) break;
      await new Promise(resolve=>setTimeout(resolve,125));
    }
    const config=window.slateMessengerInitial || await bridge('boot');
    applyConfig(config);
    page=appRoot();
    if (embedded) {
      draw();
      app.hidden=false;
      bridge('layoutReady');
    } else {
      receive(config.error ? config : await bridge('view',{target:0}));
      draw();
      app.hidden=false;
      requestAnimationFrame(()=>requestAnimationFrame(()=>bridge('layoutReady')));
      await syncNoticesAndCalls(config);
    }
    setInterval(async ()=>{
      if (active && page==='calls' && !activeCall()) updateCall(await bridge('callStatus'),false);
    },3000);
    setInterval(()=>{if(active && (!snapshot || page==='thread' || page==='inbox')) refresh()},1500);
  }

  start();
})();
