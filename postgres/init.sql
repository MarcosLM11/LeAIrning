-- Runs only when the data volume is created. Local development only: the passwords are public.
CREATE USER keycloak PASSWORD 'keycloak';
CREATE DATABASE keycloak OWNER keycloak;
REVOKE CONNECT ON DATABASE keycloak FROM PUBLIC;

CREATE USER user_service PASSWORD 'user_service';
CREATE DATABASE user_db OWNER user_service;
REVOKE CONNECT ON DATABASE user_db FROM PUBLIC;

CREATE USER chat_service PASSWORD 'chat_service';
CREATE DATABASE chat_db OWNER chat_service;
REVOKE CONNECT ON DATABASE chat_db FROM PUBLIC;

CREATE USER notebook_service PASSWORD 'notebook_service';
CREATE DATABASE notebook_db OWNER notebook_service;
REVOKE CONNECT ON DATABASE notebook_db FROM PUBLIC;

CREATE USER source_service PASSWORD 'source_service';
CREATE DATABASE source_db OWNER source_service;
REVOKE CONNECT ON DATABASE source_db FROM PUBLIC;

CREATE USER ingestion_service PASSWORD 'ingestion_service';
CREATE DATABASE ingestion_db OWNER ingestion_service;
REVOKE CONNECT ON DATABASE ingestion_db FROM PUBLIC;
