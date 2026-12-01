# API da concessionária (WampServer)

Backend PHP 8.1+ com PDO/MySQL para uso local no WampServer. O Android acessa esta API REST; ele nunca se conecta diretamente ao MySQL.

## Instalação no WampServer

### Passo a passo completo

1. Instale o WampServer e inicie o serviço Apache e MySQL.
2. Crie a pasta da API dentro do diretório público do Wamp:
   - `C:\wamp64\www\concessionaria-api`
3. Copie os arquivos do backend para essa pasta, mantendo a estrutura:
   - `C:\wamp64\www\concessionaria-api\public\`
   - `C:\wamp64\www\concessionaria-api\database\`
   - `C:\wamp64\www\concessionaria-api\config.php`
   - `C:\wamp64\www\concessionaria-api\create_admin.php`
4. Abra o phpMyAdmin em `http://localhost/phpmyadmin`.
5. No phpMyAdmin, importe o arquivo `database/schema.sql`.
6. O script faz automaticamente:
   - `CREATE DATABASE IF NOT EXISTS concessionaria;`
   - `USE concessionaria;`
   - criação das tabelas `usuarios`, `clientes`, `marcas`, `veiculos`, `vendas` e `api_sessoes`
7. O banco fica no MySQL do WampServer, em `localhost:3306`, e não dentro do projeto Android.
8. Copie `config.example.php` para `config.php` e configure:

```php
<?php
return [
    'database' => [
        'host' => '127.0.0.1',
        'port' => 3306,
        'name' => 'concessionaria',
        'user' => 'root',
        'password' => '',
    ],
];
```

9. Esse `config.php` é local e não deve ser enviado ao repositório.
10. Habilite `mod_rewrite` no Apache e confirme que `AllowOverride All` está permitido para a pasta `www`; isso permite que as rotas do `public/.htaccess` funcionem e que o cabeçalho de autenticação chegue ao PHP.
11. Aponte o DocumentRoot para `C:\wamp64\www\concessionaria-api\public` ou configure um alias para essa pasta.
12. A URL base local da API geralmente será:
   - `http://localhost/concessionaria-api/public/api/v1/`
13. Crie o primeiro usuário administrador a partir da pasta do backend:
   - `php create_admin.php admin admin@example.com "Administrador"`
14. O sistema pedirá a senha e salva apenas o hash seguro no banco.

### Onde guardar cada parte no computador

- Projeto Android (separado do backend):
  - `C:\Users\SeuUsuario\Documents\concessionaria\`
- API PHP no Wamp:
  - `C:\wamp64\www\concessionaria-api\`
- Banco de dados:
  - dentro do MySQL do WampServer, acessível pelo phpMyAdmin em `localhost`

### Configuração no app Android

- Emulador Android Studio: `http://10.0.2.2/concessionaria-api/public/api/v1/`
- Celular físico na mesma rede: `http://192.168.1.20/concessionaria-api/public/api/v1/`
- Use somente HTTP em desenvolvimento local; em produção use HTTPS.

Emulador Android Studio: configure `API_BASE_URL` como `http://10.0.2.2/concessionaria-api/public/api/v1/`. Em aparelho físico, use o endereço IP local do computador e permita o tráfego Apache no firewall. HTTP sem TLS é somente para desenvolvimento local; use HTTPS antes de disponibilizar a API em uma rede não confiável.

## Rotas

Todas as respostas usam `{ "data": ... }` ou `{ "error": { "code": "...", "message": "..." } }`. Exceto login, todas exigem `Authorization: Bearer <token>`.

| Método | Rota | Acesso |
|---|---|---|
| POST | `auth/login` | Público; corpo `{ "usuario": "...", "senha": "..." }` (email também aceito) |
| POST | `auth/logout` | Autenticado |
| GET | `dashboard` | Autenticado |
| GET/POST | `usuarios` | Administrador; ao criar, informe nome, email, cargo e senha — o identificador interno é gerado automaticamente |
| GET/PUT/DELETE | `usuarios/{id}` | Administrador |
| GET/POST | `clientes`, `marcas`, `veiculos` | Autenticado |
| GET/PUT/DELETE | `clientes/{id}`, `marcas/{id}`, `veiculos/{id}` | Autenticado |
| GET | `vendas`, `vendas/{id}` | Autenticado |
| POST | `vendas` | Autenticado; vendedor autenticado é registrado como responsável |

O `GET /dashboard` inclui `total_vendas` (quantidade de registros de venda) e `total_ganhos` (soma bruta dos valores registrados em `vendas.valor_venda`).

O `POST /veiculos` aceita `quantidade_estoque` para informar quantas unidades iguais estão disponíveis; esse número também pode ser ajustado ao editar o veículo. O `POST /vendas` recebe `cliente_id`, `itens` (lista de `{ "veiculo_id": 1, "quantidade": 2 }`), `data_venda` (`YYYY-MM-DD`) e `forma_pagamento`. O app permite selecionar um cliente, um ou mais cadastros de veículos e a quantidade de unidades de cada um, sem ultrapassar o estoque. Em uma transação, a API bloqueia os registros, confere o estoque, registra uma linha por veículo cadastrado e reduz a quantidade disponível. Se qualquer quantidade não estiver mais disponível, cancela toda a venda. Requisições antigas com `veiculo_id` ou `veiculo_ids` continuam aceitas e registram uma unidade por veículo. O painel soma as unidades disponíveis e vendidas. Funcionários podem entrar usando o email e a senha; o identificador interno `usuario` é gerado automaticamente ao criá-los pelo app. Exclusões de clientes, marcas, veículos e funcionários referenciados são recusadas pela integridade referencial do MySQL.

Se o banco já existia antes do controle de quantidades, faça backup e execute `php migrate_inventory.php` no terminal, dentro da pasta do backend. O script detecta o que já foi aplicado, adiciona as quantidades de estoque e vendas que faltam, troca o índice exclusivo antigo por um não exclusivo e amplia os campos monetários. É seguro executá-lo novamente se uma migração anterior parou no meio. Depois, copie também `backend/public/index.php` atualizado para a pasta do Wamp. O app e o backend precisam usar o mesmo banco atualizado; a API informa explicitamente quando detecta que faltam colunas dessa migração.

## Modelo de dados

`marcas 1:N veiculos`, `clientes 1:N vendas`, `usuarios 1:N vendas` e `veiculos 1:0..1 vendas`. `api_sessoes` guarda apenas o hash SHA-256 dos tokens aleatórios com expiração; senhas usam `password_hash`/`password_verify`.
