const byId = id => document.getElementById(id)
const statusNames = { NEW:'Новое', IN_PROGRESS:'В работе', RESOLVED:'На проверке',
  CLOSED:'Закрыто', ON_REVISION:'На доработке', COMMENT:'Комментарий', ASSIGN:'Назначение' }
const roles = { BUG:'DEV', QUESTION:'SUPPORT', TEST:'QA', APPROVAL:'MANAGER' }
let me, people, selected
function element(tag, text, parent) {
  const node = document.createElement(tag)
  node.textContent = text
  parent.append(node)
  return node
}
function handle(error) { byId('error').textContent = error.message }
async function api(path, data) {
  byId('error').textContent = ''
  const response = await fetch('/api/'+path, {
    method: data ? 'POST' : 'GET',
    headers: {'Content-Type':'application/json', Authorization: 'Bearer '+(me?.token || '')},
    body: JSON.stringify(data)
  })
  const result = await response.json()
  if (!response.ok) throw Error(result.message || 'Проверьте введённые данные')
  return result
}
async function login() {
  selected = null
  byId('detail').replaceChildren()
  byId('list').replaceChildren()
  me = await api('login',{email:byId('account').value+'@lab.test',password:'demo1234'})
  people = await api('employees')
  await refresh()
}
async function refresh() {
  const tickets = await api('tickets')
  const list = byId('list')
  list.replaceChildren()
  byId('detail').replaceChildren()
  if (!tickets.length) {
    element('p','У вас пока нет обращений. Создайте первое или выберите другой аккаунт.',list)
    return
  }
  if (!tickets.some(t=>t.id===selected)) selected=tickets[0].id
  for (const ticket of tickets) {
    const card=element('button',ticket.title,list)
    element('small','#'+ticket.id+' · '+statusNames[ticket.status],card)
    if (ticket.id===selected) card.className='active'
    card.onclick=()=>{selected=ticket.id; refresh().catch(handle)}
  }
  const data=await api('tickets/'+selected)
  if (selected===data.ticket.id) render(data)
}
function render({ticket:t,events}) {
  const panel=byId('detail')
  panel.replaceChildren()
  const name=id=>people.find(p=>p.id===id)?.name || 'Не назначен'
  element('small','#'+t.id+' · '+statusNames[t.status],panel)
  element('h2',t.title,panel)
  element('p',t.description,panel)
  element('small','Автор — '+name(t.authorId)+'   /   Исполнитель — '+name(t.assigneeId),panel)
  for (const e of events) {
    const row=element('p',e.body,panel)
    row.prepend(element('small',e.name+' · '+statusNames[e.kind]+' · '+new Date(e.created_at).toLocaleString('ru'),row))
  }
  if(t.status==='CLOSED') return
  const input=element('textarea','',panel)
  input.placeholder='Комментарий или причина возврата'
  input.maxLength=2000
  const actions=element('section','',panel)
  function button(label,action,employee) {
    const b=element('button',label,actions)
    b.onclick=async()=>{
      b.disabled=true
      try {
        const text=['COMMENT','ON_REVISION'].includes(action)?input.value:''
        await api('tickets/'+t.id+'/actions',{action,text,employeeId:employee?.value})
        await refresh()
      } catch(error) {handle(error); b.disabled=false}
    }
  }
  button('Комментировать','COMMENT')
  if(t.assigneeId===me.id) {
    if(['NEW','ON_REVISION'].includes(t.status)) button('Взять в работу','IN_PROGRESS')
    if(t.status==='IN_PROGRESS') button('Передать на проверку','RESOLVED')
  }
  if(t.status==='RESOLVED' && (me.id===t.authorId || me.role==='MANAGER')) {
    button('Вернуть на доработку','ON_REVISION')
    button('Закрыть','CLOSED')
  }
  if(me.role==='MANAGER') {
    const pick=element('select','',actions)
    for(const person of people.filter(p=>p.role===roles[t.category])) {
      element('option',person.name,pick).value=person.id
    }
    if(pick.length) button('Назначить','ASSIGN',pick)
  }
}
byId('account').onchange=()=>login().catch(handle)
byId('reload').onclick=()=>refresh().catch(handle)
byId('create').onclick=()=>byId('modal').showModal()
byId('cancel').onclick=()=>byId('modal').close()
byId('draft').onsubmit=async event=>{
  event.preventDefault()
  const form=event.target
  try {
    const ticket=await api('tickets',Object.fromEntries(new FormData(form)))
    selected=ticket.id
    form.reset()
    byId('modal').close()
    await refresh()
  } catch(error) {byId('modal').close(); handle(error)}
}
login().catch(handle)
