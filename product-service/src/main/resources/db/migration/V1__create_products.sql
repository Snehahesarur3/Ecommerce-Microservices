create table products (
    id             bigserial primary key,
    sku            varchar(40)    not null unique,
    name           varchar(150)   not null,
    description    varchar(1000),
    category       varchar(60)    not null,
    price          numeric(12, 2) not null check (price > 0),
    stock_quantity integer        not null check (stock_quantity >= 0),   -- stock can never go negative
    version        bigint         not null default 0,                     -- optimistic locking
    created_at     timestamptz    not null default now(),
    updated_at     timestamptz    not null default now()
);

create index idx_products_category on products (category);
