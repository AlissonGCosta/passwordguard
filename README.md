# PasswordGuard

O PasswordGuard é uma API REST em Java e Spring Boot para gerenciar um cofre de senhas por usuário. Cada pessoa pode cadastrar uma conta, fazer login e criar, listar, atualizar ou excluir as próprias credenciais.

Uma entrada do cofre reúne **título, observação e senha**. Por exemplo, o título pode ser “E-mail pessoal” e a observação, “Conta usada para newsletters”. Apenas o campo de senha passa pela criptografia do cofre.

## Como funciona

1. O usuário cria uma conta. A aplicação usa BCrypt para gerar o hash da senha de login.
2. Após validar as credenciais, a API emite um token JWT. Nas rotas do cofre, envie o cabeçalho `Authorization: Bearer <token>`.
3. A API identifica o proprietário pelo token e cifra cada senha com AES-GCM antes de gravá-la.
4. A listagem filtra as entradas pelo proprietário. Para alterar ou excluir uma entrada, a aplicação consulta o ID da credencial junto com o ID do usuário autenticado.

**O que a API devolve?** A implementação atual retorna o valor cifrado no campo `password`. Embora o serviço de criptografia tenha um método de decifragem, as rotas do cofre não expõem a senha em texto aberto.

## Rotas principais

| Método | Caminho | Operação |
| --- | --- | --- |
| POST | `/v1/users/register` | Criar uma conta |
| POST | `/v1/auth/login` | Obter um JWT |
| POST | `/v1/passwords/register` | Salvar uma credencial |
| GET | `/v1/passwords` | Listar as credenciais da conta autenticada |
| PUT | `/v1/passwords/{passwordId}` | Atualizar uma credencial |
| DELETE | `/v1/passwords/{passwordId}` | Excluir uma credencial |

Exemplo de corpo JSON para cadastrar uma credencial de teste em `POST /v1/passwords/register`:

```json
{
  "titlePassword": "E-mail pessoal",
  "observation": "Conta usada para newsletters",
  "password": "Exemplo-Ficticio-42!"
}
```

## Executar localmente no Windows

Instale o **JDK 25** e abra o PowerShell na raiz do projeto. O repositório inclui o Maven Wrapper (`mvnw.cmd`).

O perfil padrão, `dev`, usa o banco **H2 em memória**. Os dados se perdem quando o processo termina. Use apenas credenciais fictícias para testar.

A aplicação exige duas chaves distintas, cada uma com 32 bytes codificados em Base64. `JWT_SIGNING_KEY` assina os tokens e `VAULT_ENCRYPTION_KEY` cifra as senhas do cofre. O exemplo gera chaves temporárias para a sessão atual do PowerShell.

```powershell
function New-PasswordGuardDevKey {
    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $rng.GetBytes($bytes)
        [Convert]::ToBase64String($bytes)
    } finally {
        $rng.Dispose()
    }
}

$env:JWT_SIGNING_KEY = New-PasswordGuardDevKey
$env:VAULT_ENCRYPTION_KEY = New-PasswordGuardDevKey
.\mvnw.cmd spring-boot:run
```

Mantenha as chaves fora do repositório. Se usar um banco persistente, preserve a chave do cofre. Gerar outra chave impede a leitura dos dados cifrados com a anterior.

## Testes

Para executar a suíte, use o comando abaixo na raiz do projeto:

```powershell
.\mvnw.cmd test
```

Os testes incluem validação de requisições, armazenamento de senhas cifradas e isolamento entre contas. Um dos cenários verifica se um administrador sem credenciais próprias recebe uma lista vazia quando outro usuário tem uma senha cadastrada.

## Onde explorar o código

- [PasswordController](src/main/java/br/costa/passwordguard/controller/PasswordController.java) recebe as requisições e extrai a identidade do JWT.
- [PasswordService](src/main/java/br/costa/passwordguard/service/password/PasswordService.java) aplica as regras do cofre.
- [EncriptPass](src/main/java/br/costa/passwordguard/service/password/EncriptPass.java) implementa a criptografia e a decifragem.
- [PasswordApiTests](src/test/java/br/costa/passwordguard/PasswordApiTests.java) reúne os cenários de teste das rotas do cofre.
