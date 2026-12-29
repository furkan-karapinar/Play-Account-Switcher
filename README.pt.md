![Play Account Switcher: um cartão sendo puxado de uma carteira de couro](docs/banner-pt.jpg)

# Play Account Switcher

**Escolha qual conta do Google paga as compras no app em um celular Android com root. Sem desinstalar apps, sem sair da conta, sem apagar dados.**

[English](README.md) | [Türkçe](README.tr.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | [Español](README.es.md) | [Italiano](README.it.md) | **Português** | [Русский](README.ru.md)

> [!IMPORTANT]
> É preciso ter **root**. O app altera um banco de dados interno da Play Store; uma atualização da Play Store pode fazer com que ele pare de funcionar.
> Testado em um único celular até agora: veja [Testado com](#testado-com). Sem vínculo com o Google.

| Guia | Contas | Configurações | Cores |
|---|---|---|---|
| ![Guia animado: uma mão puxa um cartão para fora do bolso e depois desliza para os lados](docs/guide-pt.gif) | ![Tela principal: a conta que paga fora da carteira, as outras no bolso](docs/main-pt.jpg) | ![Configurações: idioma, cor do couro, privacidade, bloco, restauração](docs/settings-pt.jpg) | ![A mesma tela em couro bordô](docs/color-pt.jpg) |

*As contas e fotos das imagens são dados de exemplo, capturados em uma cópia do app criada para isso.*

## Por que existe

Tenho duas contas do Google no celular, e o saldo está na segunda. Todos os apps instalados continuavam cobrando na primeira. O normal seria reinstalar o app pela outra conta, sair da primeira ou apagar os dados da Play Store. Eu não queria fazer nada disso.

A Play Store guarda uma conta para cada app instalado. O Play Account Switcher muda esse registro em todos os apps de uma vez.

## O que faz

- Mostra cada conta do Google do celular como um cartão. Deslize um cartão para cima e essa conta passa a pagar.
- Troca todos os apps **que já estão na biblioteca do Play dessa conta** e não mexe nos outros. O contador mostra quantos: `64/64 apps trocados`.
- Guarda a conta original de cada app e pode restaurar todas.
- Bloco nas Configurações rápidas: um toque passa para a próxima conta.
- Pode ocultar os e-mails e os nomes nos cartões.
- Inglês, turco, alemão, francês, espanhol, italiano, português e russo. Segue o idioma do sistema até você escolher outro.
- Seis cores de couro.

### O que não faz

- Não compra nada, não muda preços, não transfere saldo entre contas nem burla o pagamento.
- Não pode usar uma conta que nunca obteve o app. Abra a página do app na Play Store com essa conta e instale uma vez; assim ele aparece na biblioteca dela.
- Não muda a conta que você usa **dentro** de um jogo ou app, só a conta em que o Google Play cobra.
- Funciona apenas com o usuário principal do celular, não com perfis de trabalho nem outros usuários.

## Requisitos

- Android 12 (API 31) ou mais recente
- Root com o comando `su`. Testado com KernelSU; o Magisk deve funcionar, mas não foi testado
- Google Play Store e pelo menos duas contas do Google conectadas

### Testado com

| | |
|---|---|
| Celular | POCO F7 (25053PC47G) |
| Sistema | Android 16 (API 36), HyperOS OS3.0.11.0.WOLCNXM, patch de segurança 2026-01-01 |
| Root | KernelSU 3.0.1 (32967) |
| Google Play Store | 48.1.28-31 (84812830) |
| Google Play Services | 26.49.34 (264934035) |
| Google Services Framework | 16-13928101 |

Se funcionar ou falhar em outro celular ou versão da Play Store, abra uma issue com esses dados.

## Instalação e uso

1. Baixe o APK em [Releases](https://github.com/furkan-karapinar/Play-Account-Switcher/releases) e instale.
2. Abra o app e permita o root. No KernelSU, ative o superusuário para o Play Account Switcher no app gerenciador.
3. Deslize para os lados até achar a conta e depois deslize o cartão dela para cima. Um guia animado curto mostra isso na primeira abertura; o ponto de interrogação embaixo à esquerda abre o guia de novo.
4. Se um jogo ou app estava aberto, feche e abra de novo.
5. Antes de confirmar uma compra, confira a conta que aparece na janela de pagamento do Google Play.

**Para desfazer:** Configurações → Restaurar as contas originais. Faça isso antes de desinstalar o Play Account Switcher; a desinstalação não devolve as contas ao que eram.

## Como funciona

```mermaid
flowchart TD
    A["Um cartão é deslizado para cima"] --> B["su, depois app_process executa o Core como root"]
    B --> C["A Play Store é encerrada à força"]
    C --> D["A conta original de cada app é salva"]
    D --> E["A nova conta é gravada em localappstate.db,<br/>em uma única transação"]
    E --> F["O dono do arquivo e o rótulo SELinux voltam para a Play Store"]
    F --> G["A Play Store lê o novo registro ao iniciar de novo"]
```

Dois bancos de dados da Play Store importam aqui:

- `localappstate.db` tem uma linha por app, com uma coluna `account`.
- `library.db` informa qual conta tem qual app.

Pelos testes, a Play Store cobra na conta de `localappstate.db` **se** essa conta tiver o app. Se não tiver, usa a primeira conta que tenha. Por isso o Play Account Switcher só mexe nos apps que a conta escolhida tem, e o contador segue a mesma regra.

A Play Store mantém esses registros na memória, por isso é encerrada antes da mudança. Os dados dela não são apagados.

Não há serviço em segundo plano nem módulo Xposed. [`Core.java`](src/tr/playhesap/Core.java) é a única parte que roda como root. Ele inicia, faz uma tarefa e termina.

## Permissões

| Permissão | Para quê |
|---|---|
| Root | Ler e alterar os registros da Play Store, ler a lista de contas |
| `QUERY_ALL_PACKAGES` | Contar só os apps que ainda estão instalados |
| `INTERNET` | Baixar a foto de perfil em tamanho grande do servidor de imagens do Google, uma vez por foto |

Fora esse download, o app não faz requisições de rede. Não tem servidor, análise de uso nem anúncios.

## Arquivos que lê e altera

**Lê**

| Arquivo | O que obtém |
|---|---|
| `/data/system_de/0/accounts_de.db` | Nomes das contas do Google. Senhas e tokens de login ficam em outro arquivo, que nunca é aberto |
| `…/com.android.vending/databases/library.db` | Qual conta tem qual app |
| `…/com.android.vending/databases/localappstate.db` | A conta registrada para cada app |
| `…/com.android.vending/shared_prefs/finsky.xml` | País do Play de cada conta, para o símbolo da moeda |
| `…/com.google.android.gms/files/images/people/` | Foto de perfil pequena |
| `…/com.google.android.gms/files/managed/mdisync/` | Nome e endereço da foto de perfil |

**Altera**

| Arquivo | O que muda |
|---|---|
| `…/com.android.vending/databases/localappstate.db` | Só a coluna `account` da tabela `appstate` |
| `/data/adb/playhesap/ilk-yedek.tsv` | Criado pelo app: a conta original de cada app. Apagado depois de uma restauração |
| Dados do próprio Play Account Switcher | Idioma, cor, ocultação, última conta escolhida, fotos de perfil baixadas |

`…` significa `/data/data`.

## Compilação

Você precisa de Bash (Git Bash no Windows), JDK 17 ou mais recente e o SDK do Android com platform 36 e build-tools 36.0.0. Não usa Gradle nem bibliotecas.

```bash
git clone https://github.com/furkan-karapinar/Play-Account-Switcher.git
cd Play-Account-Switcher
./build.sh
```

Isso gera `PlayAccountSwitcher.apk`, assinado com a sua chave de depuração do Android (`~/.android/debug.keystore`). Defina `ANDROID_HOME` se o SDK não estiver na pasta padrão. Um APK compilado por você não pode atualizar o de Releases, porque as chaves de assinatura são diferentes.

| Arquivo | Função |
|---|---|
| `Core.java` | Parte root: lê e grava os bancos de dados, backup, restauração |
| `Wallet.java` | Executa o `Core` e transforma a saída em contas |
| `MainActivity.java` | Tela da carteira e gestos de deslizar |
| `GuideActivity.java` | Guia animado |
| `CardView.java`, `PocketView.java`, `Skin.java` | Desenho: cartões, bolso, couro |
| `SettingsActivity.java`, `Prefs.java` | Configurações e idiomas |
| `SwitchTile.java` | Bloco das Configurações rápidas |

Para adicionar um idioma, copie `res/values/strings.xml` para `res/values-xx/`, traduza e adicione `xx` a `LANGUAGES` em `Prefs.java`.

## Situação

Escrito para o meu próprio celular, onde uso o app. Issues e pull requests são bem-vindos; não posso prometer suporte a todos os celulares nem a todas as versões da Play Store. Use por sua conta e risco.

## Licença

[MIT](LICENSE), © Furkan Karapınar. Você pode usar, alterar e compartilhar o código desde que mantenha o aviso de copyright e o texto da licença. A fonte Rubik está sob a [SIL Open Font License](licenses/Rubik-OFL.txt).

Google Play e Android são marcas da Google LLC. Este projeto não é feito nem endossado pelo Google.
