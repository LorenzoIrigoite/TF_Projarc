-- Malha aérea inicial (mesmos aeroportos e aerovias da PT1).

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
