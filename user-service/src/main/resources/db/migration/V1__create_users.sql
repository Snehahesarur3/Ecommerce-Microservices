create table users (
    id            bigserial primary key,
    email         varchar(254) not null unique,
    full_name     varchar(120) not null,
    password_hash varchar(100) not null,     -- BCrypt hash, never the plain password
    roles         varchar(100) not null,     -- comma-separated, e.g. USER or USER,ADMIN
    created_at    timestamptz  not null default now()
);
