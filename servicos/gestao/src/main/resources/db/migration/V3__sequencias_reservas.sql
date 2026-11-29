-- Sequências com incremento 50 para as reservas: permitem ao Hibernate inserir as reservas de uma
-- aprovação em lote (JDBC batch) em vez de uma ida ao banco por slot. Começam acima de qualquer id
-- gerado pela coluna identity original.
create sequence reserva_altitude_seq start with 100000 increment by 50;
create sequence reserva_vaga_seq start with 100000 increment by 50;
