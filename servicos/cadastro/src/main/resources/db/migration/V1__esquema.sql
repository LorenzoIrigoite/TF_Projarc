-- Cadastro da rede aérea (PostgreSQL; compatível com H2 em modo PostgreSQL).

create table aeroporto (
    codigo           varchar(4)   primary key,
    nome             varchar(200) not null,
    quantidade_vagas int          not null check (quantidade_vagas > 0)
);

-- Aerovias são imutáveis: a aplicação apenas insere e consulta.
create table aerovia (
    id           varchar(20) primary key,
    origem       varchar(4)  not null references aeroporto (codigo),
    destino      varchar(4)  not null references aeroporto (codigo),
    distancia_km int         not null check (distancia_km > 0),
    constraint ck_aerovia_orientada check (origem <> destino)
);
