-- Malha aérea inicial do enunciado, pilotos e aeronaves de demonstração.

insert into aeroporto (codigo, nome, quantidade_vagas) values
    ('POA', 'Aeroporto Internacional Salgado Filho - Porto Alegre', 41),
    ('FLN', 'Aeroporto Internacional de Florianópolis/Hercílio Luz', 16),
    ('CWB', 'Aeroporto Internacional Afonso Pena - Curitiba', 26),
    ('GRU', 'Aeroporto Internacional de São Paulo/Guarulhos', 115);

insert into aerovia (id, origem, destino, distancia_km) values
    ('R1', 'POA', 'FLN', 363),
    ('R2', 'POA', 'GRU', 865),
    ('R3', 'GRU', 'POA', 865),
    ('R4', 'FLN', 'CWB', 245),
    ('R5', 'CWB', 'FLN', 245),
    ('R6', 'CWB', 'GRU', 360),
    ('R7', 'GRU', 'CWB', 360),
    ('R8', 'FLN', 'POA', 363);

insert into piloto (id, nome) values
    (1, 'Ana Souza'),
    (2, 'Bruno Lima'),
    (3, 'Carla Mendes'),
    (4, 'Diego Rocha');
-- Novos pilotos recebem identificadores a partir de 100.
alter table piloto alter column id restart with 100;

insert into aeronave (prefixo, categoria, velocidade_cruzeiro_kmh, autonomia_km, empresa_manutencao,
                      companhia_aerea, capacidade_passageiros, capacidade_toneladas) values
    ('PT-PAR', 'PARTICULAR',            500, 1500, 'AeroManutenção Sul', null,         null, null),
    ('PT-CUR', 'PARTICULAR',            400,  400, 'Oficina Curta',      null,         null, null),
    ('PR-PAX', 'COMERCIAL_PASSAGEIROS', 850, 3000, null,                 'Voa Sul',    180,  null),
    ('PR-PAS', 'COMERCIAL_PASSAGEIROS', 800, 1200, null,                 'Céu Azul',   120,  null),
    ('PR-CRG', 'COMERCIAL_CARGA',       750, 2500, null,                 'TransCarga', null, 20),
    ('PR-CAR', 'COMERCIAL_CARGA',       600, 1800, null,                 'Rota Cargas', null, 12);
