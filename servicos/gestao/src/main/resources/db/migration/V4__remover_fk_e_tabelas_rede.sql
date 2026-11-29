-- Gestão deixa de ser dona do cadastro mestre da malha (spec PT2 §7).
-- Identificadores em plano_voo/trecho/reserva_* permanecem como colunas, sem FK.
-- V2 ainda insere aeroporto/aerovia (histórico de prod); esta migração descarta essas tabelas.
-- Pilotos e aeronaves de V2 não são afetados.

alter table plano_voo drop constraint if exists plano_voo_origem_fkey;
alter table plano_voo drop constraint if exists plano_voo_destino_fkey;
alter table trecho drop constraint if exists trecho_aerovia_id_fkey;
alter table reserva_altitude drop constraint if exists reserva_altitude_aerovia_id_fkey;
alter table reserva_vaga drop constraint if exists reserva_vaga_codigo_aeroporto_fkey;
alter table aerovia drop constraint if exists aerovia_origem_fkey;
alter table aerovia drop constraint if exists aerovia_destino_fkey;

drop table if exists aerovia cascade;
drop table if exists aeroporto cascade;
