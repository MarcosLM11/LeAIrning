-- Runs only when the data volume is created. Local development only: the passwords are public.
CREATE USER keycloak PASSWORD 'keycloak';
CREATE DATABASE keycloak OWNER keycloak;

CREATE USER user_service PASSWORD 'user_service';
CREATE DATABASE user_db OWNER user_service;

CREATE USER chat_service PASSWORD 'chat_service';
CREATE DATABASE chat_db OWNER chat_service;
