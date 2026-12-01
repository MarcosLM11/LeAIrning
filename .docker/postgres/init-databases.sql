CREATE ROLE notebook LOGIN PASSWORD 'notebook';
CREATE DATABASE notebook_db OWNER notebook;

CREATE ROLE source LOGIN PASSWORD 'source';
CREATE DATABASE source_db OWNER source;
