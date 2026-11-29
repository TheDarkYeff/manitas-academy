alter table videos add column para_discapacidad boolean not null default false;

comment on column videos.para_discapacidad is 'Declara si la clase está destinada solo a estudiantes con discapacidad; sin detalle médico.';
