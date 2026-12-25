create table audit(
  request_time timestamp,
  request_method text,
  request jsonb,
  user jsonb,
  state jsonb,
  response jsonb
);
comment on column audit.request_method is 'Customized audit column example';

create table cron_job_history(
  uuid varchar(36),
  job_name varchar(60) not null,
  start_time timestamp not null,
  end_time timestamp,
  status text not null check (status in ('running', 'success', 'error')),
  details text
);
comment on table cron_job_history is 'Job run history';

create table cron_job_queue(
  id bigint,
  job_name varchar(60) not null,
  params bytea not null,
  enqueued_time timestamp not null
);
comment on table cron_job_queue is 'Waiting job runs shared by all nodes. params is a Java object serialization.';

create table cron_job_queue_seq(
  id integer default 1,
  next_id bigint default 0 not null
);
comment on table cron_job_queue_seq is 'One row (id = 1). next_id allocates cron_job_queue ids. Updating the row locks queue changes.';

create table cron_job_status(
  job_name varchar(60),
  stats_since timestamp not null,
  status text not null check (status in ('running', 'success', 'error')),
  start_count bigint default 0 not null,
  success_count bigint default 0 not null,
  error_count bigint default 0 not null,
  collision_count bigint default 0 not null,
  last_run_status text check (last_run_status in ('success', 'error')),
  last_start_time timestamp,
  last_success_time timestamp,
  last_success_details text,
  last_error_time timestamp,
  last_error_details text
);
comment on table cron_job_status is 'Automatic process status control';

create table deferred_file_body_info(
  sha_256 varchar(64),
  size bigint not null,
  path varchar(240) not null
);

create table deferred_file_info(
  id bigint,
  filename varchar(240) not null,
  upload_time timestamp not null,
  content_type varchar(100) not null,
  sha_256 varchar(64) not null
);

create table deferred_request(
  username varchar(50) not null,
  priority integer not null,
  request_time timestamp not null,
  status varchar(5) not null check (status in ('OK', 'ERR', 'QUEUE', 'EXE', 'DEL')),
  topic varchar(50) not null,
  request_hash varchar(100),
  request bytea not null,
  response_time timestamp,
  response_headers bytea,
  response_entity_file_id bigint,
  response_entity_file_sha_256 varchar(64)
);

create table file_body_info(
  sha_256 varchar(64),
  size bigint not null,
  path varchar(240) not null
);

create table file_info(
  id bigint,
  filename varchar(240) not null,
  upload_time timestamp not null,
  content_type varchar(100) not null,
  sha_256 varchar(64) not null
);

create table files_on_disk(
  path varchar(512)
);
comment on table files_on_disk is 'Aged stored file paths listed during file cleanup. Emptied when that step finishes.';

create table person(
  code varchar(12),
  name varchar(80),
  surname varchar(80),
  wealth numeric(12, 2),
  email varchar(80)
);

create table user(
  id numeric(12),
  name varchar(80),
  password varchar(90)
);

create table user_role(
  user_id numeric(12),
  role varchar(30)
);

create table validation(
  code varchar(30),
  context varchar(100) not null,
  expression varchar(500) not null,
  message varchar(500) not null
);
comment on column validation.context is 'Context - view name';
comment on column validation.expression is 'Expression - javascript logical expression';
comment on column validation.message is 'Message - error message, if expression evaluates to false';

create index idx_audit_request_time on audit(request_time);

alter table cron_job_history add constraint pk_cron_job_history primary key (uuid);
create index idx_cron_job_history_start_time on cron_job_history(start_time);
create index idx_cron_job_history_job_name_start_time on cron_job_history(job_name, start_time);

alter table cron_job_queue add constraint pk_cron_job_queue primary key (id);
create index idx_cron_job_queue_job_name_id on cron_job_queue(job_name, id);

alter table cron_job_queue_seq add constraint pk_cron_job_queue_seq primary key (id);

alter table cron_job_status add constraint pk_cron_job_status primary key (job_name);

alter table deferred_file_body_info add constraint pk_deferred_file_body_info primary key (sha_256);

alter table deferred_file_info add constraint pk_deferred_file_info primary key (id);

alter table deferred_request add constraint pk_deferred_request primary key (request_hash);
create index idx_deferred_request_priority_request_time on deferred_request(priority, request_time);
create index idx_deferred_request_username on deferred_request(username);

alter table file_body_info add constraint pk_file_body_info primary key (sha_256);

alter table file_info add constraint pk_file_info primary key (id);

alter table files_on_disk add constraint pk_files_on_disk primary key (path);

alter table person add constraint pk_person primary key (code);

alter table user add constraint pk_user primary key (id);

alter table user_role add constraint pk_user_role primary key (user_id, role);

alter table validation add constraint pk_validation primary key (code);

alter table deferred_file_info add constraint fk_deferred_file_info_sha_256 foreign key (sha_256) references deferred_file_body_info(sha_256);
alter table file_info add constraint fk_file_info_sha_256 foreign key (sha_256) references file_body_info(sha_256);
alter table user_role add constraint fk_user_role_user_id foreign key (user_id) references user(id);
