create table orders (
    id           bigserial primary key,
    user_id      bigint         not null,          -- id from user-service (no cross-database foreign key)
    user_email   varchar(254)   not null,
    status       varchar(30)    not null,
    total_amount numeric(12, 2) not null check (total_amount >= 0),
    created_at   timestamptz    not null default now(),
    updated_at   timestamptz    not null default now()
);
create index idx_orders_user on orders (user_id, created_at desc);

-- Name and price are copied at order time, so later product edits don't change past orders.
create table order_items (
    id           bigserial primary key,
    order_id     bigint         not null references orders (id) on delete cascade,
    product_id   bigint         not null,
    product_sku  varchar(40)    not null,
    product_name varchar(150)   not null,
    unit_price   numeric(12, 2) not null,
    quantity     integer        not null check (quantity > 0),
    line_total   numeric(12, 2) not null
);
create index idx_order_items_order on order_items (order_id);
