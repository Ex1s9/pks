import { useCallback, useEffect, useState } from 'react'
import { api, downloadCsv, queryString } from './api'
import { useAuth } from './auth'

const STATUS = ['NEW', 'IN_PROGRESS', 'APPROVED', 'REJECTED', 'CANCELLED']
const PRIORITY = ['LOW', 'MEDIUM', 'HIGH']
const ROLES = ['VIEWER', 'OPERATOR', 'ADMINISTRATOR']
const ZONE_TYPES = ['PUBLIC', 'EDUCATIONAL', 'LABORATORY', 'SERVICE', 'ADMINISTRATIVE']
const ru = {
  NEW: 'Новая', IN_PROGRESS: 'В работе', APPROVED: 'Одобрена', REJECTED: 'Отклонена',
  CANCELLED: 'Отменена', LOW: 'Низкий', MEDIUM: 'Средний', HIGH: 'Высокий',
  VIEWER: 'Наблюдатель', OPERATOR: 'Оператор', ADMINISTRATOR: 'Администратор',
  PUBLIC: 'Общая', EDUCATIONAL: 'Учебная', LABORATORY: 'Лаборатория',
  SERVICE: 'Служебная', ADMINISTRATIVE: 'Административная',
}
const fmt = (value) => value ? new Date(value).toLocaleString('ru-RU') : '—'

function ErrorBox({ error }) {
  return error ? <div className="error" role="alert">{error.message || String(error)}</div> : null
}
function Loading() { return <div className="loading">Загрузка…</div> }
function Pager({ page, setPage }) {
  if (!page) return null
  return <div className="pager">
    <button disabled={page.first} onClick={() => setPage(page.number - 1)}>← Назад</button>
    <span>Страница {page.number + 1} из {Math.max(page.totalPages, 1)} · {page.totalElements} записей</span>
    <button disabled={page.last} onClick={() => setPage(page.number + 1)}>Далее →</button>
  </div>
}

function Login() {
  const { login } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  async function submit(event) {
    event.preventDefault(); setBusy(true); setError(null)
    try { await login(email, password) } catch (e) { setError(e) } finally { setBusy(false) }
  }
  return <main className="auth-page"><form className="auth-card" onSubmit={submit}>
    <div className="brand-mark">КД</div><h1>Контроль доступа</h1>
    <p className="muted">Войдите в рабочую систему</p>
    <label>Электронная почта<input type="email" required autoFocus value={email} onChange={e => setEmail(e.target.value)} /></label>
    <label>Пароль<input type="password" required value={password} onChange={e => setPassword(e.target.value)} /></label>
    <ErrorBox error={error} /><button className="primary" disabled={busy}>{busy ? 'Входим…' : 'Войти'}</button>
    <details><summary>Демонстрационные аккаунты</summary>
      <small>viewer@example.org / Viewer123!<br />operator@example.org / Operator123!</small>
    </details>
  </form></main>
}

function PasswordChange() {
  const { changePassword, logout } = useAuth()
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirm: '' })
  const [error, setError] = useState(null)
  async function submit(e) {
    e.preventDefault(); setError(null)
    if (form.newPassword !== form.confirm) return setError(new Error('Новые пароли не совпадают'))
    try { await changePassword(form.currentPassword, form.newPassword) } catch (err) { setError(err) }
  }
  return <main className="auth-page"><form className="auth-card" onSubmit={submit}>
    <h1>Смена пароля</h1><p className="muted">Для продолжения задайте новый пароль: минимум 8 символов, заглавная и строчная буквы, цифра.</p>
    <label>Текущий пароль<input type="password" required value={form.currentPassword} onChange={e => setForm({...form, currentPassword:e.target.value})} /></label>
    <label>Новый пароль<input type="password" required pattern="(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}" value={form.newPassword} onChange={e => setForm({...form, newPassword:e.target.value})} /></label>
    <label>Повторите пароль<input type="password" required value={form.confirm} onChange={e => setForm({...form, confirm:e.target.value})} /></label>
    <ErrorBox error={error} /><button className="primary">Сменить пароль</button><button type="button" className="link" onClick={logout}>Выйти</button>
  </form></main>
}

function RequestForm({ item, zones, onClose, onSaved }) {
  const [form, setForm] = useState(() => ({
    justification: item?.justification || '', status: item?.status || 'NEW',
    accessDays: item?.accessDays || 1, urgent: item?.urgent || false,
    requesterId: item?.requester?.id || '', recipientId: item?.recipient?.id || '',
    approverId: item?.approver?.id || '', zoneIds: item?.zones?.map(z => z.id) || [],
    tags: item?.tags?.join(', ') || '', version: item?.version,
  }))
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  async function submit(e) {
    e.preventDefault(); setBusy(true); setError(null)
    const body = {...form, accessDays:Number(form.accessDays), requesterId:Number(form.requesterId),
      recipientId:Number(form.recipientId), approverId:form.approverId ? Number(form.approverId) : null,
      zoneIds:form.zoneIds.map(Number), tags:form.tags.split(',').map(x=>x.trim()).filter(Boolean)}
    try {
      await api(item ? `/requests/${item.id}` : '/requests', { method:item ? 'PUT':'POST', body })
      onSaved()
    } catch (err) { setError(err) } finally { setBusy(false) }
  }
  function zone(id) {
    setForm({...form, zoneIds:form.zoneIds.includes(id) ? form.zoneIds.filter(x=>x!==id) : [...form.zoneIds,id]})
  }
  return <div className="overlay"><form className="modal wide" onSubmit={submit}>
    <div className="modal-head"><h2>{item ? `Редактирование ${item.code}` : 'Новая заявка'}</h2><button type="button" className="icon" onClick={onClose}>×</button></div>
    <div className="form-grid">
      <label className="span-2">Обоснование<textarea required maxLength="2000" rows="4" value={form.justification} onChange={e=>setForm({...form,justification:e.target.value})}/></label>
      <label>Статус<select value={form.status} onChange={e=>setForm({...form,status:e.target.value})}>{STATUS.map(x=><option key={x} value={x}>{ru[x]}</option>)}</select></label>
      <label>Срок доступа, дней<input type="number" min="1" max="3650" required value={form.accessDays} onChange={e=>setForm({...form,accessDays:e.target.value})}/></label>
      <label>ID заявителя<input type="number" min="1" required value={form.requesterId} onChange={e=>setForm({...form,requesterId:e.target.value})}/></label>
      <label>ID получателя<input type="number" min="1" required value={form.recipientId} onChange={e=>setForm({...form,recipientId:e.target.value})}/></label>
      <label>ID согласующего (необязательно)<input type="number" min="1" value={form.approverId} onChange={e=>setForm({...form,approverId:e.target.value})}/></label>
      <label>Теги через запятую<input value={form.tags} onChange={e=>setForm({...form,tags:e.target.value})}/></label>
      <label className="check"><input type="checkbox" checked={form.urgent} onChange={e=>setForm({...form,urgent:e.target.checked})}/> Срочная заявка</label>
      <fieldset className="span-2"><legend>Зоны доступа</legend><div className="checks">{zones.filter(z=>z.enabled).map(z=><label className="check" key={z.id}><input type="checkbox" checked={form.zoneIds.includes(z.id)} onChange={()=>zone(z.id)}/>{z.name}</label>)}</div></fieldset>
    </div>
    <ErrorBox error={error}/><div className="actions"><button type="button" onClick={onClose}>Отмена</button><button className="primary" disabled={busy || !form.zoneIds.length}>Сохранить</button></div>
  </form></div>
}

function Notes({ requestId, canEdit }) {
  const [notes, setNotes] = useState([])
  const [draft, setDraft] = useState('')
  const [error, setError] = useState(null)
  const load = useCallback(()=>api(`/requests/${requestId}/notes`).then(setNotes).catch(setError),[requestId])
  useEffect(load,[load])
  async function save(note, content, pinned) {
    try {
      await api(note ? `/requests/${requestId}/notes/${note.id}` : `/requests/${requestId}/notes`,
        {method:note?'PUT':'POST', body:{content,pinned}})
      setDraft(''); load()
    } catch(e){setError(e)}
  }
  async function remove(id) {
    if (!confirm('Удалить заметку?')) return
    try { await api(`/requests/${requestId}/notes/${id}`,{method:'DELETE'}); load() } catch(e){setError(e)}
  }
  return <section><h3>Заметки</h3><ErrorBox error={error}/>
    {canEdit && <div className="note-add"><textarea placeholder="Новая заметка" value={draft} onChange={e=>setDraft(e.target.value)}/><button disabled={!draft.trim()} onClick={()=>save(null,draft,false)}>Добавить</button></div>}
    <div className="notes">{notes.map(n=><article className={`note ${n.pinned?'pinned':''}`} key={n.id}>
      <div><strong>{n.pinned?'📌 ':''}{n.author}</strong><small>{fmt(n.updatedAt)}</small></div><p>{n.content}</p>
      {canEdit&&<div className="inline-actions"><button onClick={()=>save(n,n.content,!n.pinned)}>{n.pinned?'Открепить':'Закрепить'}</button><button onClick={()=>{const v=prompt('Текст заметки',n.content);if(v)save(n,v,n.pinned)}}>Изменить</button><button className="danger-link" onClick={()=>remove(n.id)}>Удалить</button></div>}
    </article>)}</div>
  </section>
}

function RequestDetails({ id, onClose, reload }) {
  const { canEdit, isAdmin } = useAuth()
  const [item,setItem]=useState(null), [error,setError]=useState(null)
  useEffect(()=>{api(`/requests/${id}`).then(setItem).catch(setError)},[id])
  async function action(path, method='POST') {
    try { await api(`/requests/${id}${path}`,{method}); reload(); onClose() } catch(e){setError(e)}
  }
  return <div className="overlay"><div className="modal wide"><div className="modal-head"><h2>Карточка заявки</h2><button className="icon" onClick={onClose}>×</button></div>
    <ErrorBox error={error}/>{!item?<Loading/>:<>
      <div className="details"><div><small>Код</small><strong>{item.code}</strong></div><div><small>Статус</small><strong>{ru[item.status]}</strong></div><div><small>Приоритет</small><strong>{ru[item.priority]}</strong></div><div><small>Срок</small><strong>{item.accessDays} дн.</strong></div>
      <div><small>Заявитель</small><strong>{item.requester.displayName} (ID {item.requester.id})</strong></div><div><small>Получатель</small><strong>{item.recipient.displayName} (ID {item.recipient.id})</strong></div><div><small>Согласующий</small><strong>{item.approver?.displayName||'—'}</strong></div><div><small>Версия</small><strong>{item.version}</strong></div></div>
      <p><b>Обоснование:</b> {item.justification}</p><p><b>Зоны:</b> {item.zones.map(z=>z.name).join(', ')}</p><p><b>Теги:</b> {[...item.tags].join(', ')||'—'}</p>
      {canEdit&&<div className="actions">{item.archived?<button onClick={()=>action('/restore')}>Восстановить</button>:<button onClick={()=>action('','DELETE')}>Архивировать</button>}{isAdmin&&item.archived&&<button className="danger" onClick={()=>confirm('Удалить безвозвратно?')&&action('/permanent','DELETE')}>Удалить навсегда</button>}</div>}
      <Notes requestId={id} canEdit={canEdit}/></>}
  </div></div>
}

function ImportPanel({ onClose, reload }) {
  const [file,setFile]=useState(null),[preview,setPreview]=useState(null),[result,setResult]=useState(null),[mode,setMode]=useState('CREATE_ONLY'),[error,setError]=useState(null)
  async function inspect() {
    const data=new FormData(); data.append('file',file)
    try{setPreview(await api('/requests/import/preview',{method:'POST',body:data}));setResult(null)}catch(e){setError(e)}
  }
  async function apply(){
    try{const value=await api('/requests/import/apply',{method:'POST',body:{token:preview.token,mode}});setResult(value);reload()}catch(e){setError(e)}
  }
  const errors=result?.errors||preview?.errors||[]
  return <div className="overlay"><div className="modal"><div className="modal-head"><h2>Импорт CSV</h2><button className="icon" onClick={onClose}>×</button></div>
    <input type="file" accept=".csv,text/csv" onChange={e=>{setFile(e.target.files[0]);setPreview(null)}}/><button onClick={inspect} disabled={!file}>Проверить файл</button><ErrorBox error={error}/>
    {preview&&<><div className="summary-line"><span className="ok">Корректных: {preview.validCount}</span><span className="bad">Ошибок: {preview.errorCount}</span></div>
      <label>Режим<select value={mode} onChange={e=>setMode(e.target.value)}><option value="CREATE_ONLY">Только новые</option><option value="UPSERT_BY_CODE">Создать или обновить по коду</option></select></label>
      <button className="primary" disabled={preview.errorCount>0||result} onClick={apply}>Применить</button></>}
    {result&&<p className="success">Создано: {result.created}, обновлено: {result.updated}</p>}
    {errors.length>0&&<div className="row-errors">{errors.map((x,i)=><div key={i}>Строка {x.row}: {x.message}</div>)}</div>}
  </div></div>
}

function RequestsPage() {
  const {canEdit,isAdmin}=useAuth()
  const [data,setData]=useState(null),[zones,setZones]=useState([]),[error,setError]=useState(null)
  const [filters,setFilters]=useState({search:'',status:'',priority:'',urgent:'',archived:false,zoneId:'',tag:'',accessDaysMin:'',accessDaysMax:'',accessDaysOp:'',accessDaysValue:'',page:0,size:20,sort:'createdAt,desc'})
  const [selected,setSelected]=useState([]),[edit,setEdit]=useState(undefined),[details,setDetails]=useState(null),[importing,setImporting]=useState(false)
  const load=useCallback(()=>{setError(null);api(`/requests?${queryString(filters)}`).then(setData).catch(setError)},[filters])
  useEffect(load,[load]); useEffect(()=>{api(`/zones?includeDisabled=${isAdmin}`).then(setZones).catch(setError)},[isAdmin])
  function patch(values){setFilters({...filters,...values,page:values.page??0});setSelected([])}
  async function bulk(operation) {
    const body={operation,ids:selected}
    if(operation==='CHANGE_STATUS') body.status=prompt('Статус: '+STATUS.join(', '),'IN_PROGRESS')
    if(operation==='ADD_TAG'||operation==='REMOVE_TAG') body.tag=prompt('Тег')
    if((body.status===null)||(body.tag===null))return
    try{const result=await api('/requests/bulk',{method:'POST',body});if(result.errors.length)alert(result.errors.map(x=>`${x.id}: ${x.error}`).join('\n'));setSelected([]);load()}catch(e){setError(e)}
  }
  return <><div className="page-head"><div><h1>Заявки</h1><p>Управление доступом сотрудников</p></div><div className="actions"><button onClick={()=>downloadCsv(queryString(filters))}>Экспорт CSV</button>{canEdit&&<><button onClick={()=>setImporting(true)}>Импорт</button><button className="primary" onClick={()=>setEdit(null)}>+ Новая заявка</button></>}</div></div>
    <div className="panel filters"><input placeholder="Поиск" value={filters.search} onChange={e=>patch({search:e.target.value})}/><select value={filters.status} onChange={e=>patch({status:e.target.value})}><option value="">Все статусы</option>{STATUS.map(x=><option key={x} value={x}>{ru[x]}</option>)}</select><select value={filters.priority} onChange={e=>patch({priority:e.target.value})}><option value="">Любой приоритет</option>{PRIORITY.map(x=><option key={x} value={x}>{ru[x]}</option>)}</select><select value={filters.zoneId} onChange={e=>patch({zoneId:e.target.value})}><option value="">Все зоны</option>{zones.map(z=><option key={z.id} value={z.id}>{z.name}</option>)}</select><input placeholder="Тег" value={filters.tag} onChange={e=>patch({tag:e.target.value})}/><select value={filters.urgent} onChange={e=>patch({urgent:e.target.value})}><option value="">Срочность: любая</option><option value="true">Срочные</option><option value="false">Несрочные</option></select>
      <input type="number" min="1" placeholder="Дней от" value={filters.accessDaysMin} onChange={e=>patch({accessDaysMin:e.target.value})}/><input type="number" min="1" placeholder="Дней до" value={filters.accessDaysMax} onChange={e=>patch({accessDaysMax:e.target.value})}/><select value={filters.accessDaysOp} onChange={e=>patch({accessDaysOp:e.target.value})}><option value="">Доп. условие</option><option value="eq">Равно</option><option value="gt">Больше</option><option value="gte">Не меньше</option><option value="lt">Меньше</option><option value="lte">Не больше</option></select><input type="number" min="1" placeholder="Значение дней" value={filters.accessDaysValue} onChange={e=>patch({accessDaysValue:e.target.value})}/><label className="check"><input type="checkbox" checked={filters.archived} onChange={e=>patch({archived:e.target.checked})}/> Архив</label>
      <select value={filters.sort} onChange={e=>patch({sort:e.target.value})}><option value="createdAt,desc">Сначала новые</option><option value="createdAt,asc">Сначала старые</option><option value="accessDays,desc">Срок: убывание</option><option value="priority,desc">Приоритет</option></select>
    </div><ErrorBox error={error}/>
    {selected.length>0&&canEdit&&<div className="bulk"><b>Выбрано: {selected.length}</b><button onClick={()=>bulk(filters.archived?'RESTORE':'ARCHIVE')}>{filters.archived?'Восстановить':'В архив'}</button><button onClick={()=>bulk('CHANGE_STATUS')}>Сменить статус</button><button onClick={()=>bulk('ADD_TAG')}>Добавить тег</button><button onClick={()=>bulk('REMOVE_TAG')}>Удалить тег</button></div>}
    {!data?<Loading/>:<div className="table-wrap"><table><thead><tr><th><input type="checkbox" checked={data.content.length>0&&selected.length===data.content.length} onChange={e=>setSelected(e.target.checked?data.content.map(x=>x.id):[])}/></th><th>Код</th><th>Статус</th><th>Получатель</th><th>Зоны</th><th>Срок</th><th>Приоритет</th><th>Создана</th><th></th></tr></thead><tbody>{data.content.map(x=><tr key={x.id} className={x.urgent?'urgent':''}><td><input type="checkbox" checked={selected.includes(x.id)} onChange={e=>setSelected(e.target.checked?[...selected,x.id]:selected.filter(id=>id!==x.id))}/></td><td><button className="link" onClick={()=>setDetails(x.id)}>{x.code}</button></td><td><span className={`badge ${x.status}`}>{ru[x.status]}</span></td><td>{x.recipient.displayName}</td><td>{[...x.zones].map(z=>z.name).join(', ')}</td><td>{x.accessDays}</td><td>{x.urgent?'⚡ ':''}{ru[x.priority]}</td><td>{fmt(x.createdAt)}</td><td>{canEdit&&<button onClick={()=>setEdit(x)}>Изменить</button>}</td></tr>)}</tbody></table></div>}
    <Pager page={data} setPage={page=>patch({page})}/>
    {edit!==undefined&&<RequestForm item={edit} zones={zones} onClose={()=>setEdit(undefined)} onSaved={()=>{setEdit(undefined);load()}}/>}{details&&<RequestDetails id={details} onClose={()=>setDetails(null)} reload={load}/>} {importing&&<ImportPanel onClose={()=>setImporting(false)} reload={load}/>}
  </>
}

function AnalyticsPage(){
  const [data,setData]=useState(null),[error,setError]=useState(null)
  useEffect(()=>{api('/analytics/summary').then(setData).catch(setError)},[])
  if(error)return <ErrorBox error={error}/>; if(!data)return <Loading/>
  const groups=[['По статусу',data.byStatus],['По приоритету',data.byPriority],['По зонам',data.byZone]]
  return <><div className="page-head"><div><h1>Аналитика</h1><p>Сводка по заявкам</p></div></div><div className="cards">{[['Всего',data.total],['Активных',data.active],['Архивных',data.archived],['Срочных',data.urgent],['Средний срок',`${data.averageAccessDays.toFixed(1)} дн.`]].map(x=><div className="card" key={x[0]}><small>{x[0]}</small><strong>{x[1]}</strong></div>)}</div><div className="group-grid">{groups.map(([title,items])=><section className="panel" key={title}><h2>{title}</h2>{Object.entries(items).map(([k,v])=><div className="metric" key={k}><span>{ru[k]||k}</span><b>{v}</b></div>)}</section>)}</div></>
}

function ZonesPage(){
  const {isAdmin}=useAuth(); const [items,setItems]=useState([]),[error,setError]=useState(null)
  const load=()=>api(`/zones?includeDisabled=${isAdmin}`).then(setItems).catch(setError)
  useEffect(load,[isAdmin])
  async function edit(item){
    const name=prompt('Название зоны',item?.name||''); if(!name)return
    const type=prompt(`Тип: ${ZONE_TYPES.join(', ')}`,item?.type||'PUBLIC'); if(!ZONE_TYPES.includes(type))return alert('Неизвестный тип')
    try{await api(item?`/zones/${item.id}`:'/zones',{method:item?'PUT':'POST',body:{name,type}});load()}catch(e){setError(e)}
  }
  async function toggle(item){try{await api(`/zones/${item.id}/${item.enabled?'disable':'enable'}`,{method:'POST'});load()}catch(e){setError(e)}}
  return <><div className="page-head"><div><h1>Зоны</h1><p>Справочник зон доступа</p></div>{isAdmin&&<button className="primary" onClick={()=>edit(null)}>+ Создать зону</button>}</div><ErrorBox error={error}/><div className="cards zones">{items.map(x=><div className={`card ${!x.enabled?'disabled':''}`} key={x.id}><div><small>{ru[x.type]}</small><strong>{x.name}</strong><span>{x.enabled?'Активна':'Отключена'}</span></div>{isAdmin&&<div className="actions"><button onClick={()=>edit(x)}>Изменить</button><button onClick={()=>toggle(x)}>{x.enabled?'Отключить':'Включить'}</button></div>}</div>)}</div></>
}

function UsersPage(){
  const empty={firstName:'',lastName:'',middleName:'',organizationalRoleName:'',email:'',roles:['VIEWER'],enabled:true,temporaryPassword:''}
  const [page,setPage]=useState(null),[number,setNumber]=useState(0),[editing,setEditing]=useState(undefined),[form,setForm]=useState(empty),[temporary,setTemporary]=useState(null),[error,setError]=useState(null)
  const load=useCallback(()=>api(`/admin/users?page=${number}&size=20`).then(setPage).catch(setError),[number]); useEffect(load,[load])
  function open(item){setEditing(item||null);setForm(item?{firstName:item.firstName,lastName:item.lastName,middleName:item.middleName||'',email:item.email,roles:[...item.roles],enabled:item.enabled}:empty)}
  function role(name){setForm({...form,roles:form.roles.includes(name)?form.roles.filter(x=>x!==name):[...form.roles,name]})}
  async function save(e){e.preventDefault();try{const body={...form};if(!body.temporaryPassword)body.temporaryPassword=null;const result=await api(editing?`/admin/users/${editing.id}`:'/admin/users',{method:editing?'PUT':'POST',body});if(!editing)setTemporary(result.temporaryPassword);setEditing(undefined);load()}catch(err){setError(err)}}
  async function reset(item){if(!confirm(`Сбросить пароль ${item.email}?`))return;try{const r=await api(`/admin/users/${item.id}/reset-password`,{method:'POST'});setTemporary(r.temporaryPassword)}catch(e){setError(e)}}
  return <><div className="page-head"><div><h1>Пользователи</h1><p>Учетные записи и роли</p></div><button className="primary" onClick={()=>open(null)}>+ Создать</button></div><ErrorBox error={error}/>{temporary&&<div className="temporary"><b>Временный пароль (показывается один раз):</b><code>{temporary}</code><button onClick={()=>navigator.clipboard.writeText(temporary)}>Копировать</button><button onClick={()=>setTemporary(null)}>Скрыть</button></div>}
    {!page?<Loading/>:<div className="table-wrap"><table><thead><tr><th>Имя</th><th>Email</th><th>Роли</th><th>Статус</th><th></th></tr></thead><tbody>{page.content.map(x=><tr key={x.id}><td>{x.lastName} {x.firstName} {x.middleName}</td><td>{x.email}</td><td>{[...x.roles].map(r=>ru[r]).join(', ')}</td><td>{x.enabled?'Активен':'Отключён'}{x.passwordChangeRequired?' · смена пароля':''}</td><td><div className="inline-actions"><button onClick={()=>open(x)}>Изменить</button><button onClick={()=>reset(x)}>Сбросить пароль</button></div></td></tr>)}</tbody></table></div>}<Pager page={page} setPage={setNumber}/>
    {editing!==undefined&&<div className="overlay"><form className="modal" onSubmit={save}><div className="modal-head"><h2>{editing?'Редактирование':'Новый пользователь'}</h2><button type="button" className="icon" onClick={()=>setEditing(undefined)}>×</button></div><div className="form-grid"><label>Имя<input required value={form.firstName} onChange={e=>setForm({...form,firstName:e.target.value})}/></label><label>Фамилия<input required value={form.lastName} onChange={e=>setForm({...form,lastName:e.target.value})}/></label><label>Отчество<input value={form.middleName} onChange={e=>setForm({...form,middleName:e.target.value})}/></label><label>Email<input type="email" required value={form.email} onChange={e=>setForm({...form,email:e.target.value})}/></label>{!editing&&<><label>Должность<input required value={form.organizationalRoleName} onChange={e=>setForm({...form,organizationalRoleName:e.target.value})}/></label><label>Временный пароль (можно пустым)<input type="password" minLength="8" value={form.temporaryPassword} onChange={e=>setForm({...form,temporaryPassword:e.target.value})}/></label></>}<fieldset className="span-2"><legend>Роли</legend>{ROLES.map(x=><label className="check" key={x}><input type="checkbox" checked={form.roles.includes(x)} onChange={()=>role(x)}/>{ru[x]}</label>)}</fieldset><label className="check"><input type="checkbox" checked={form.enabled} onChange={e=>setForm({...form,enabled:e.target.checked})}/> Активен</label></div><ErrorBox error={error}/><div className="actions"><button type="button" onClick={()=>setEditing(undefined)}>Отмена</button><button className="primary" disabled={!form.roles.length}>Сохранить</button></div></form></div>}
  </>
}

function AuditPage(){
  const [data,setData]=useState(null),[page,setPage]=useState(0),[search,setSearch]=useState(''),[error,setError]=useState(null)
  useEffect(()=>{const timer=setTimeout(()=>api(`/admin/audit?${queryString({search,page,size:20,sort:'occurredAt,desc'})}`).then(setData).catch(setError),250);return()=>clearTimeout(timer)},[search,page])
  return <><div className="page-head"><div><h1>Аудит</h1><p>Журнал действий системы</p></div></div><div className="panel"><input className="search-wide" placeholder="Поиск по журналу" value={search} onChange={e=>{setSearch(e.target.value);setPage(0)}}/></div><ErrorBox error={error}/>{!data?<Loading/>:<div className="table-wrap"><table><thead><tr><th>Время</th><th>Пользователь</th><th>Событие</th><th>Объект</th><th>Описание</th><th>Correlation ID</th></tr></thead><tbody>{data.content.map(x=><tr key={x.id}><td>{fmt(x.occurredAt)}</td><td>{x.accountEmail||'—'}</td><td>{x.eventType}</td><td>{x.entityType||'—'} {x.entityId||''}</td><td>{x.description}</td><td><code>{x.correlationId||'—'}</code></td></tr>)}</tbody></table></div>}<Pager page={data} setPage={setPage}/></>
}

export default function App(){
  const auth=useAuth(),[page,setPage]=useState('requests'),[menu,setMenu]=useState(false)
  if(auth.loading)return <Loading/>; if(!auth.user)return <Login/>; if(auth.user.passwordChangeRequired)return <PasswordChange/>
  const nav=[['requests','Заявки'],['analytics','Аналитика'],['zones','Зоны'],...(auth.isAdmin?[['users','Пользователи'],['audit','Аудит']]:[])]
  const pages={requests:<RequestsPage/>,analytics:<AnalyticsPage/>,zones:<ZonesPage/>,users:<UsersPage/>,audit:<AuditPage/>}
  return <div className="app"><header><button className="menu-button" onClick={()=>setMenu(!menu)}>☰</button><div className="logo">КД <span>Контроль доступа</span></div><div className="account"><span><b>{auth.user.name}</b><small>{auth.user.email}</small></span><button onClick={auth.logout}>Выйти</button></div></header><div className="layout"><aside className={menu?'open':''}>{nav.map(([id,label])=><button className={page===id?'active':''} key={id} onClick={()=>{setPage(id);setMenu(false)}}>{label}</button>)}<div className="role">{auth.user.roles.map(r=>ru[r]).join(', ')}</div></aside><main className="content">{pages[page]||pages.requests}</main></div></div>
}
