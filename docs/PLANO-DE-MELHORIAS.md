# Vibe Pilates: plano de melhorias

Proposta baseada na leitura do código atual (back-end, telas, CSS e imagens). O sistema não foi executado, então os problemas abaixo vêm do código, não de testes na tela.

## 1. Objetivo

Transformar o projeto acadêmico em um sistema que o estúdio usaria no dia a dia:

- **Aluno:** ver horários com vaga, reservar, remarcar, acompanhar o plano e pagar, principalmente pelo celular.
- **Gestor e equipe:** saber quem vem hoje, o que está lotado, quem está devendo e quem está sumindo.

**Fora do escopo agora:** app nativo, loja de produtos, rede social entre alunos, emissão de nota fiscal, troca de Java/Spring/MongoDB.

**Premissas a confirmar:** o estúdio pode ter mais de um polo (como hoje) e as turmas são pequenas, com limite de vagas.

---

## 2. Diagnóstico do que existe

### 2.1 Segurança (resolver antes de qualquer outra coisa)

| Problema | Onde | Consequência |
|---|---|---|
| Todas as rotas são `permitAll` | `SecurityConfig` | Qualquer pessoa lê, altera e apaga tudo |
| `GET /usuario` devolve CPF, endereço e hash da senha | `UsuarioController` | Vazamento de dados pessoais (LGPD) |
| `/usuario/recuperar-senha` pede só e-mail e senha nova | `UsuarioController` | Qualquer pessoa toma qualquer conta |
| `permissao` vem do navegador no cadastro e no `PUT` | `login.js`, `UsuarioController` | Qualquer um vira Administrador |
| `DELETE /matricula/limparTodos` aberto | `MatriculaController` | Apaga a base com uma requisição |
| Permissão conferida só no `localStorage` | `app.js` | Telas de admin liberadas editando o navegador |
| Chat identifica a pessoa pelo nome enviado pelo cliente | `WebSocketConfig` | Dá para se passar por outra pessoa; homônimos se misturam |

### 2.2 Bugs que aparecem no uso

- O calendário gera as aulas **a partir de hoje** pela duração do plano, porque a matrícula não guarda data de início. O plano nunca vence.
- O link "Calendário" e o menu de admin leem o `localStorage` uma vez só. Logo após o login, o link pode apontar para `/calendario/null` e o menu de admin não aparece até recarregar.
- Mensagens do chat em tempo real não são salvas. Quem não está com a conversa aberta não recebe nada, e não há lista de conversas.
- A tela de usuários abre um `EventSource` em `/sse/usuario`, que não existe no back-end.
- O `PUT /usuario` sem o campo `estado` reativa uma conta inativa, pois o padrão é `true`.
- O login quebra para usuário sem `permissao`, porque `Map.of` não aceita nulo.
- Não há limite de vagas, nem bloqueio de matrícula duplicada ou validação dos dados.
- `login.css` aponta para `Fundo-M-Place.png`, que não existe.

### 2.3 Visual e experiência

- Cabeçalho escrito "Pilates Site" em vez da marca; rodapé com telefone e e-mail de exemplo e imagens vazias.
- Cinza `#D9D9D9`, preto e verde neon `#15dc5b`: linguagem de academia ou de tecnologia, não de Pilates.
- Onze arquivos CSS globais, com estilos de botão, modal e formulário repetidos.
- Pouca adaptação para celular (menu com largura fixa, sem menu móvel).
- A home é um título e um botão gigante. Não explica o estúdio, as aulas nem os planos.

---

## 3. Redesign

### 3.1 Conceito: "Terra e movimento"

Um estúdio acolhedor e elegante: tons de argila e areia, fotografia com luz quente, arcos e formas orgânicas.

- **Elementos de assinatura:** fotos recortadas em arco, ondas orgânicas em argila e o selo circular do estúdio.
- **Níveis das turmas:** um pequeno ícone de mola colorido, sempre com o nome do nível ao lado.
- **Calma:** bastante espaço, poucos blocos, fotos grandes.

### 3.2 Paleta

Terracotta & Sand, escolhida a partir das referências.

| Nome | Hex | Uso |
|---|---|---|
| Linho | `#F8F3EC` | Fundo principal |
| Areia | `#E9D8C5` | Fundo secundário, detalhes |
| Terracota | `#C47E68` | Cor principal em detalhes e gráficos (não usar com texto pequeno) |
| Argila escura | `#895644` | Botões e blocos com texto claro |
| Café | `#49372F` | Texto, menu lateral, seção escura |
| Texto secundário | `#705A4F` | Apoio |
| Branco quente | `#FFFCF8` | Cartões |

Níveis das aulas (sempre acompanhados do nome): iniciante `#D9A96C`, intermediário `#C47E68`, avançado `#49372F`.

### 3.3 Tipografia e identidade

- **Gloock** (serifa de alto contraste): títulos e logotipo.
- **WindSong** (cursiva): só em frases grandes e no selo, nunca em texto pequeno.
- **Figtree**: corpo e interface.
- Logotipo provisório: "Vibe" com duas folhas e "PILATES STUDIO" espaçado.
- Elementos: fotos em arco, selo circular com estrelas e ondas orgânicas em argila.
- Fotografia de estúdio em tons quentes. As fotos da prévia são do Unsplash (cópias em `docs/figuras/`); no site real, trocar por fotos do próprio estúdio.
- Onde há foto: no site público e só uma miniatura no login. App do aluno e painel da equipe não usam fotos.
- Login: cartão central, mostrar senha, manter conectado, criar conta, recuperação por link no e-mail (sem revelar se a conta existe), erros no próprio campo e aceite de privacidade no cadastro.
- Preços fictícios: R$ 189 (1x), R$ 289 (2x) e R$ 369 (3x por semana).

### 3.4 Regras de componentes

- Cantos: 12 px em campos, 20 px em painéis, botões em pílula.
- Sombra só no que flutua (modal, menu). O resto se separa por fundo e espaço.
- Texto alinhado à esquerda; centralizado só em estados vazios e confirmações.
- Alvos de toque de 44 px no mínimo, foco visível por teclado.
- Verbos iguais no botão e na confirmação ("Reservar aula" → "Aula reservada").
- Toasts no lugar dos modais de "Sucesso! Ok". Modal só para confirmar ação destrutiva.
- Carregamento com skeleton; estado vazio sempre com um próximo passo.


### 3.5 Animações

| Onde | O que acontece | Duração |
|---|---|---|
| Home | A foto em arco se revela uma vez | 1,2 s |
| Troca de tela | Esmaecimento curto | 200 ms |
| Reservar horário | A vaga preenche e o contador muda | 250 ms |
| Listas (filtrar, cancelar) | Itens se reorganizam suavemente | 200 ms |
| Progresso do plano | A curva avança até o valor atual | 600 ms |

Curva suave sem "quique" (`cubic-bezier(.22,1,.36,1)`). Respeitar `prefers-reduced-motion`.

### 3.6 Estrutura das telas

**Aluno (celular primeiro, barra inferior):** Início · Agenda · Meu plano · Mensagens · Perfil

```
┌───────────────────────────┐
│ Olá, Marina               │
│ Próxima aula              │
│ Qua 07:00 · Reformer      │
│ Prof. Ana   [Remarcar]    │
├───────────────────────────┤
│ ~~~~~~~~●----  5 de 8     │
│ aulas usadas neste mês    │
├───────────────────────────┤
│ Seg Ter [Qua] Qui Sex     │
│ 07:00 Reformer   2 vagas  │
│ 08:00 Solo       lotada   │
└───────────────────────────┘
```

**Equipe (computador, menu lateral):** Hoje · Agenda · Alunos · Financeiro · Mensagens · Configurações

```
┌────────┬──────────────────────────────────────┐
│ Hoje   │ 14 aulas · 81% de ocupação · 3 faltas│
│ Agenda ├───────────────────────┬──────────────┤
│ Alunos │ Turmas do dia         │ Pendências   │
│ Financ.│ 07:00 Reformer 4/4    │ 3 atrasados  │
│ Msgs   │ 08:00 Solo     5/8    │ 2 experiment.│
│ Config │ [chamada]             │ 1 sumido     │
└────────┴───────────────────────┴──────────────┘
```

**Site público (sem login):** apresentação do estúdio, modalidades, horários, planos, endereço, depoimentos reais (com autorização) e "Agendar aula experimental". Hoje a primeira tela é o login.

### 3.7 Bibliotecas do front-end

Recomendação: migrar para **Vite + Vue 3 com arquivos `.vue`**, gerando o resultado em `src/main/resources/static`. O Spring continua servindo tudo na porta 8080.

| Necessidade | Biblioteca |
|---|---|
| Estilo e tokens | Tailwind CSS v4 |
| Componentes acessíveis | shadcn-vue (sobre Reka UI) |
| Ícones | Lucide (`lucide-vue-next`) |
| Animações | `motion-v`, `@formkit/auto-animate` |
| Desenho da linha na home | SVG com `motion-v` (GSAP só se precisar de algo mais complexo) |
| Estado e utilitários | Pinia, VueUse |
| Formulários e máscaras | vee-validate, Zod, maska |
| Calendário | `@fullcalendar/vue3` |
| Gráficos | Chart.js com vue-chartjs |
| Datas | date-fns |
| Notificações | vue-sonner |
| Chat | `@stomp/stompjs` (substitui o `stompjs` 2.3.3, abandonado) |

| Caminho | Ganha | Perde |
|---|---|---|
| **A. Vite + Tailwind + shadcn-vue (recomendado)** | Componentes reaproveitáveis, visual consistente, bom para portfólio | Precisa de Node no desenvolvimento e reescreve as telas |
| B. Manter sem build, só refazer o CSS | Menos mudança | Sem componentes prontos; a repetição continua |
| C. Vite + PrimeVue | Muitos componentes prontos | Visual mais genérico e difícil de personalizar |

---

## 4. Funcionalidades

### 4.1 Aluno

| Funcionalidade | Por que importa | Prioridade |
|---|---|---|
| Agenda com vagas em tempo real | Evita lotação e troca de mensagens | Essencial |
| Cancelar e remarcar com prazo (ex.: até 3 h antes) | Rotina de todo estúdio | Essencial |
| Créditos de reposição com validade | Trata faltas avisadas sem controle manual | Essencial |
| Recuperação de senha por e-mail | Corrige a falha atual | Essencial |
| Meu plano: aulas usadas, vencimento, pagamentos | Menos dúvidas na recepção | Importante |
| Aula experimental sem cadastro completo | Porta de entrada de novos alunos | Importante |
| Lista de espera com aviso | Ocupa vagas canceladas | Importante |
| Ficha de saúde (dores, lesões, restrições) com consentimento | Segurança na aula | Importante |
| Lembretes por e-mail | Reduz faltas | Importante |
| Evolução anotada pelo instrutor | Mantém o aluno motivado | Depois |
| Pagamento por Pix | Menos inadimplência | Depois |
| Instalar no celular (PWA) | Sensação de app | Depois |

### 4.2 Gestor, recepção e instrutor

| Funcionalidade | Por que importa | Prioridade |
|---|---|---|
| Grade de turmas com capacidade, instrutor e nível | Base de todo o resto | Essencial |
| Lista de presença do dia | Controle de faltas e reposições | Essencial |
| Perfis separados (admin, recepção, instrutor, aluno) | Cada um vê o que precisa | Essencial |
| Bloquear feriados e folgas, com aviso aos alunos | Evita aula fantasma | Importante |
| Ficha do aluno: plano, presença, saúde, pagamentos, notas | Tudo em um lugar | Importante |
| Financeiro: mensalidades, registro manual, atrasados | Saber quanto entra | Importante |
| Painel: ocupação por horário, alunos ativos, receita, cancelamentos | Decidir abrir ou fechar turmas | Importante |
| Caixa de mensagens da recepção | O chat passa a funcionar de verdade | Importante |
| Interessados e aulas experimentais | Acompanhar quem ainda não fechou | Depois |
| Alerta de aluno sumido (sem vir há 14 dias) | Retenção | Depois |
| Comunicados por polo | Avisos sem grupo de WhatsApp | Depois |

### 4.3 O que remover

- `/usuario/recuperar-senha` no formato atual e `DELETE /matricula/limparTodos`.
- CRUD público `/mensagemchat` (vira histórico protegido).
- Chat por nome de usuário e o código de SSE.
- Cabeçalho "Pilates Site" e rodapé de exemplo.
- Cinco folhas de ícones da Flaticon e o Boxicons.
- `js/lib/` (bibliotecas copiadas no repositório, inclusive Qalendar sem uso) e `fullcalendar.css` copiado.
- A opção "Outro (Converse com o Diretor do Polo)" vira um botão "Falar com a recepção".
- `console.log`, `System.out.println` e arquivos de IDE (`.classpath`, `.project`, `.settings`) no Git.

### 4.4 O que mudar no que já existe

| Hoje | Passa a ser |
|---|---|
| Matrícula escolhe aulas soltas, sem datas | Matrícula com início, fim e situação; reservas geradas a partir das turmas |
| Aulas e horários dentro do Polo, sem ID | Coleção `turmas` própria |
| Professor guardado como nome | ID do instrutor |
| Preço como texto | `BigDecimal` (Decimal128 no Mongo) |
| `permissao`, dia da semana como texto | Enums |
| "Polo" na interface | "Unidade" (o nome no código pode continuar) |
| Cadastro completo só ao se matricular | Passo a passo com CEP preenchido automaticamente (ViaCEP) |

---

## 5. Back-end

Continuam Java 17, Spring Boot, MongoDB e WebSocket/STOMP, em camadas controller → service → repository.

### 5.1 Base

- Spring Security com JWT em cookie `HttpOnly` e regras por perfil; proteção CSRF para o cookie.
- Cada aluno só acessa os próprios dados, inclusive no chat.
- DTOs de entrada e saída em todos os endpoints (a senha nunca sai).
- `spring-boot-starter-validation` e um `@RestControllerAdvice` com formato único de erro.
- Regras de negócio saem dos controllers para os services.
- Índices: e-mail e CPF únicos; reserva única por aluno e aula.
- Segredos em variáveis de ambiente; atualizar o Spring Boot (3.2.2 está sem suporte aberto).
- `spring-boot-starter-mail`, springdoc-openapi, testes com JUnit e Testcontainers.
- `docker-compose.yml` com MongoDB e dados de demonstração.

### 5.2 Entidades

| Entidade | Campos principais |
|---|---|
| `Usuario` | papel, ativo, dados pessoais, senha |
| `Unidade` (Polo) | nome, endereço, telefone, responsável |
| `Modalidade` | nome, descrição, duração |
| `Turma` | unidade, modalidade, instrutor, dia, hora, capacidade, nível |
| `Aula` | turma, data, situação, vagas ocupadas |
| `Reserva` | aula, aluno, situação (confirmada, cancelada, presente, falta) |
| `ListaEspera` | aula, aluno, posição |
| `Plano` | unidade, nome, frequência semanal, recorrência, preço |
| `Matricula` | aluno, plano, início, fim, situação, preço contratado |
| `CreditoReposicao` | aluno, origem, validade, usado |
| `Pagamento` | matrícula, valor, vencimento, pago em, meio |
| `FichaSaude` | aluno, restrições, consentimento |
| `Evolucao` | aluno, instrutor, data, anotação |
| `Conversa`, `Mensagem` | participantes por ID, lida em |
| `Notificacao` | destinatário, tipo, lida |
| `Lead` | contato, origem, etapa |

A vaga deve ser ocupada com uma atualização atômica (`findAndModify` só se `vagasOcupadas < capacidade`), para duas pessoas não pegarem o último lugar.

### 5.3 Endpoints principais

| Área | Exemplos |
|---|---|
| Autenticação | `POST /api/auth/login`, `/cadastro`, `/logout`, `/esqueci-senha`, `/redefinir-senha`, `GET /api/auth/eu` |
| Agenda | `GET /api/aulas?unidade=&de=&ate=` |
| Reservas | `POST /api/aulas/{id}/reservas`, `DELETE /api/reservas/{id}`, `POST /api/aulas/{id}/espera` |
| Presença | `PUT /api/aulas/{id}/presencas` |
| Gestão | `/api/turmas`, `/api/planos`, `/api/matriculas`, `/api/pagamentos`, `/api/alunos` |
| Painel | `GET /api/painel/resumo`, `/ocupacao`, `/receita` |
| Mensagens | `GET /api/conversas`, `GET /api/conversas/{id}/mensagens` + STOMP autenticado |

Tarefas agendadas (`@Scheduled`): gerar as aulas das próximas semanas, enviar lembretes, expirar créditos, marcar mensalidades atrasadas.

---

## 6. Roteiro

| Fase | Entrega | Pronto quando |
|---|---|---|
| 0. Segurança | Login real, perfis, DTOs, validação, remoção das rotas perigosas, testes | Um aluno não consegue ler nem alterar dados de outro |
| 1. Base visual | Vite, tokens, componentes, layouts, telas atuais refeitas | Tudo que existe hoje funciona no novo visual, no celular e no computador |
| 2. Agenda | Turmas, aulas com vagas, reservas, cancelamento, reposição, presença, matrícula com vigência | Aluno reserva e remarca; equipe faz a chamada |
| 3. Gestão | Ficha do aluno, financeiro, painel, mensagens persistentes, lembretes | Gestor acompanha o dia sem planilha |
| 4. Crescimento | Site público, aula experimental, lista de espera, Pix, evolução, PWA | Visitante agenda experimental sozinho |

A segurança vem primeiro porque as telas novas já nascem sobre o login certo. Cada fase rende um plano de implementação próprio.

## 7. Perguntas para refinar

1. O estúdio ainda é cliente e vai usar o sistema, ou o foco agora é portfólio? Isso muda o peso de Pix, LGPD e hospedagem.
2. Aluno tem horário fixo, agenda livre por créditos ou os dois? O plano assume horário fixo com remarcação.
3. Há logo, fotos ou cores que o estúdio já usa? Elas teriam prioridade sobre esta paleta.
