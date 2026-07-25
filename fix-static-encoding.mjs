import { readFileSync, writeFileSync } from 'node:fs';

const utf8 = new TextEncoder();

const files = [
  'src/main/resources/static/index.html',
  'src/main/resources/static/app.js'
];

const replacements = [
  ['Finan\u00c3\u00a7as', 'Finanças'],
  ['neg\u00c3\u00b3cio', 'negócio'],
  ['relat\u00c3\u00b3rios', 'relatórios'],
  ['vis\u00c3\u00a3o', 'visão'],
  ['r\u00c3\u00a1pida', 'rápida'],
  ['m\u00c3\u00aas', 'mês'],
  ['hist\u00c3\u00b3rico', 'histórico'],
  ['lan\u00c3\u00a7amentos', 'lançamentos'],
  ['sess\u00c3\u00a3o', 'sessão'],
  ['Usu\u00c3\u00a1rio', 'Usuário'],
  ['exporta\u00c3\u00a7\u00c3\u00a3o', 'exportação'],
  ['per\u00c3\u00adodo', 'período'],
  ['Descri\u00c3\u00a7\u00c3\u00a3o', 'Descrição'],
  ['sal\u00c3\u00a1rio', 'salário'],
  ['Conclu\u00c3\u00adda', 'Concluída'],
  ['Observa\u00c3\u00a7\u00c3\u00b5es', 'Observações'],
  ['\u00c3\u009altimos', 'Últimos'],
  ['Cadastros r\u00c3\u00a1pidos', 'Cadastros rápidos'],
  ['s\u00c3\u00a3o', 'são'],
  ['poupan\u00c3\u00a7a', 'poupança'],
  ['per\u00c3\u00adodo', 'período'],
  ['m\u00c3\u00aas', 'mês'],
  ['Pagamento \u00c3\u00a2\u00e2\u0080\u009a\u00c2\u00ac\u00c2\u00a2 recorrente', 'Pagamento • recorrente'],
  ['\u00c3\u00a2\u00e2\u0080\u009a\u00c2\u00ac\u00c2\u00a2', '•'],
  ['Sem dados para este m\u00c3\u00aas.', 'Sem dados para este mês.'],
  ['Falha ao exportar relat\u00c3\u00b3rio.', 'Falha ao exportar relatório.'],
  ['Acesse com o usu\u00c3\u00a1rio', 'Acesse com o usuário'],
  ['Sua sess\u00c3\u00a3o expirou. Entre novamente.', 'Sua sessão expirou. Entre novamente.'],
  ['Sess\u00c3\u00a3o encerrada.', 'Sessão encerrada.'],
  ['Bem-vindo', 'Bem-vindo']
];

for (const file of files) {
  let text = readFileSync(file, 'utf8');
  for (const [from, to] of replacements) {
    text = text.split(from).join(to);
  }
  writeFileSync(file, text, 'utf8');
}
