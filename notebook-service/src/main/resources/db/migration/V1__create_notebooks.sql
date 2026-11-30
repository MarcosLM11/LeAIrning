create table notebooks (
    id         uuid primary key,
    owner_id   varchar(255)  not null,
    title      varchar(200)  not null,
    created_at timestamptz   not null
);

create index notebooks_owner_idx on notebooks (owner_id);
