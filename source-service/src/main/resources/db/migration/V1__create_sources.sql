create table sources (
    id           uuid primary key,
    notebook_id  uuid          not null,
    owner_id     varchar(255)  not null,
    name         varchar(255)  not null,
    content_type varchar(100)  not null,
    size_bytes   bigint        not null,
    object_key   varchar(500)  not null,
    status       varchar(30)   not null,
    created_at   timestamptz   not null
);

create index sources_notebook_owner_idx on sources (notebook_id, owner_id);
