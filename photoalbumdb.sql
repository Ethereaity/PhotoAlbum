create table albums
(
    is_deleted  boolean   not null,
    category_id bigint,
    create_time timestamp(6),
    delete_time timestamp(6),
    id          bigserial not null,
    user_id     bigint,
    cover_url   varchar(255),
    description varchar(255),
    name        varchar(255),
    primary key (id)
);
create table categories
(
    is_system   boolean   not null,
    create_time timestamp(6),
    id          bigserial not null,
    name        varchar(255),
    primary key (id)
);
create table comments
(
    create_time timestamp(6),
    id          bigserial not null,
    post_id     bigint,
    user_id     bigint,
    content     varchar(255),
    primary key (id)
);
create table photos
(
    is_deleted    boolean   not null,
    album_id      bigint,
    create_time   timestamp(6),
    delete_time   timestamp(6),
    id            bigserial not null,
    user_id       bigint,
    original_name varchar(255),
    permission    varchar(255),
    tags          varchar(255),
    url           varchar(255),
    primary key (id)
);
create table post_likes
(
    id      bigserial not null,
    post_id bigint,
    user_id bigint,
    primary key (id)
);
create table posts
(
    create_time timestamp(6),
    id          bigserial not null,
    user_id     bigint,
    content     varchar(1000),
    image_urls  varchar(2000),
    primary key (id)
);
create table users
(
    enabled     boolean   not null,
    create_time timestamp(6),
    id          bigserial not null,
    avatar      varchar(255),
    bio         varchar(255),
    email       varchar(255),
    first_name  varchar(255),
    last_name   varchar(255),
    password    varchar(255),
    phone       varchar(255),
    role        varchar(255),
    username    varchar(255) unique,
    primary key (id)
);
alter table if exists albums add constraint FKfkrwxtlwtxuk5w0vjc9jplgge foreign key (category_id) references categories;
alter table if exists albums add constraint FKcfmaqhra991wm7iiddqlnw88n foreign key (user_id) references users;
alter table if exists comments add constraint FKh4c7lvsc298whoyd4w9ta25cr foreign key (post_id) references posts;
alter table if exists comments add constraint FK8omq0tc18jd43bu5tjh6jvraq foreign key (user_id) references users;
alter table if exists photos add constraint FKoamp0ftyyl46e15v3inuu6ke5 foreign key (album_id) references albums;
alter table if exists photos add constraint FKnm381g1ktlpsorbtpco2ljhuv foreign key (user_id) references users;
alter table if exists post_likes add constraint FKa5wxsgl4doibhbed9gm7ikie2 foreign key (post_id) references posts;
alter table if exists post_likes add constraint FKkgau5n0nlewg6o9lr4yibqgxj foreign key (user_id) references users;
alter table if exists posts add constraint FK5lidm6cqbc7u4xhqpxm898qme foreign key (user_id) references users;
