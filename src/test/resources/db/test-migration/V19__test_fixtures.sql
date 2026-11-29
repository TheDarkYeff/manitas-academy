-- =====================================================================
-- V19: fixtures exclusivos del perfil de prueba.
--
-- Solo se aplica cuando Spring arranca con spring.profiles.active=test.
-- Siembra los datos que ya esperan las pruebas de render y de seguridad:
-- una cuenta premium, dos cursos publicados, una matrícula y siete ítems
-- reales en el curso de redes. Ningún dato de ejemplo prohibido (V12).
-- =====================================================================

-- Cuenta de estudiante con plan mensual. El hash es un BCrypt válido; la
-- suite no inicia sesión con esta cuenta, solo la usa como principal.
insert into users (email, password_hash, full_name, role, plan, active)
select 'luisfernandocastrodamian8@gmail.com',
       '$2a$10$IPx7GXX2bOAnkkTEp1uZK.GVixfGu4TjdnJa60Rzei1Oxhw0oemkm',
       'Luis Fernando Castro Damián',
       'STUDENT',
       'MONTHLY',
       true
where not exists (
    select 1 from users
    where lower(email) = lower('luisfernandocastrodamian8@gmail.com')
);

-- Catálogo mínimo: python para el panel administrativo y redes para el panel
-- del alumno. Ni los títulos ni las imágenes son los de los seis cursos falsos
-- que V12 borró: usamos el placeholder que ya sirven las plantillas.
insert into courses (slug, title, level, lessons, free, category, summary, image, position, status)
select v.slug, v.title, v.level, v.lessons, v.free, v.category, v.summary, v.image, v.position, v.status
from (values
    ('python', 'Fundamentos de programación', 'Inicial', 0, true,
     'Programación', 'Fundamentos de programación con ejercicios prácticos.',
     '/img/course-placeholder.svg', 1, 'PUBLICADO'),
    ('redes', 'Redes para principiantes', 'Inicial', 5, false,
     'Redes', 'Redes, direccionamiento y diagnóstico paso a paso.',
     '/img/course-placeholder.svg', 2, 'PUBLICADO')
) as v(slug, title, level, lessons, free, category, summary, image, position, status)
where not exists (select 1 from courses c where c.slug = v.slug);

-- Tres sesiones reales en el curso del alumno.
insert into course_modules (course_id, title, position)
select c.id, v.title, v.position
from courses c
cross join (values
    ('Sesion 01', 1),
    ('Sesion 02', 2),
    ('Sesion 03', 3)
) as v(title, position)
where c.slug = 'redes'
  and not exists (
      select 1 from course_modules m
      where m.course_id = c.id and m.title = v.title
  );

-- Una sección por módulo: ningún ítem queda "Sin sección".
insert into course_sections (module_id, title, position)
select m.id, 'Temas de la sesion', 1
from course_modules m
join courses c on c.id = m.course_id
where c.slug = 'redes'
  and not exists (
      select 1 from course_sections s
      where s.module_id = m.id and s.title = 'Temas de la sesion'
  );

-- Tres videos con IDs públicos de 11 caracteres. Los disparadores de V14
-- crean su content_item correspondiente.
insert into videos (module_id, title, youtube_id, position)
select m.id, v.title, v.youtube_id, 1
from course_modules m
join courses c on c.id = m.course_id
join (values
    ('Sesion 01', 'Clase 01', 'dQw4w9WgXcQ'),
    ('Sesion 02', 'Clase 02', 'mENHDQ8SLsI'),
    ('Sesion 03', 'Clase 03', 'abcdefghijk')
) as v(module_title, title, youtube_id) on v.module_title = m.title
where c.slug = 'redes'
  and not exists (
      select 1 from videos vw
      where vw.module_id = m.id and vw.title = v.title
  );

-- Dos prácticas con corrección por cuestionario (marcarAlRendir = true).
insert into exercises (module_id, title, prompt, position, mark_on_quiz)
select m.id, v.title, v.prompt, 2, true
from course_modules m
join courses c on c.id = m.course_id
join (values
    ('Sesion 01', 'Practica 01', 'Cuestionario de la sesion 01.'),
    ('Sesion 02', 'Practica 02', 'Cuestionario de la sesion 02.')
) as v(module_title, title, prompt) on v.module_title = m.title
where c.slug = 'redes'
  and not exists (
      select 1 from exercises e
      where e.module_id = m.id and e.title = v.title
  );

-- Dos documentos: junto a los 5 ítems generados suman exactamente 7.
insert into content_items (module_id, source_type, source_id, title, url, position)
select m.id, 'MATERIAL', null, v.title, v.url, 3
from course_modules m
join courses c on c.id = m.course_id
join (values
    ('Sesion 02', 'Tema 01: Guía', '/uploads/materials/material-01.pdf'),
    ('Sesion 03', 'Tema 02: Guía', '/uploads/materials/material-02.pdf')
) as v(module_title, title, url) on v.module_title = m.title
where c.slug = 'redes'
  and not exists (
      select 1 from content_items i
      where i.module_id = m.id and i.title = v.title and i.source_type = 'MATERIAL'
  );

-- Todos los ítems del curso pertenecen a su sección.
update content_items i
   set section_id = s.id
  from course_sections s
  join course_modules m on m.id = s.module_id
  join courses c on c.id = m.course_id
 where i.module_id = m.id
   and c.slug = 'redes'
   and i.section_id is distinct from s.id;

-- Matrícula premium en el curso del alumno, sin avance inicial.
insert into enrollments (user_id, course_id)
select u.id, c.id
from users u
cross join courses c
where lower(u.email) = lower('luisfernandocastrodamian8@gmail.com')
  and c.slug = 'redes'
  and not exists (
      select 1 from enrollments e
      where e.user_id = u.id and e.course_id = c.id
  );
