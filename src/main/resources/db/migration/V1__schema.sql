create table employees (
 id bigint generated always as identity primary key,
 name text not null, email text unique not null, password_hash text not null,
 role text not null, active boolean not null default true
);
create table tickets (
 id bigint generated always as identity primary key,
 title text not null, description text not null, category text not null,
 author_id bigint not null references employees, assignee_id bigint references employees,
 status text not null, version bigint not null,
 check (status = 'NEW' or assignee_id is not null)
);
create index workload on tickets(assignee_id,status);
create table events (
 id bigint generated always as identity primary key,
 ticket_id bigint not null references tickets, actor_id bigint not null references employees,
 kind text not null, body text not null, created_at timestamptz not null default now()
);
create table outbox (
 id bigint generated always as identity primary key,
 event_id bigint not null references events, recipient text not null,
 attempts int not null default 0, sent_at timestamptz, unique(event_id,recipient)
);
