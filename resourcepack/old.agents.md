# Regras do Projeto & Documentação Viva (Docs-as-Code)

Este arquivo define o fluxo obrigatório para agentes de IA que atuam neste repositório (Addon de Minecraft Forge). O objetivo é manter a arquitetura limpa, economizar contexto/tokens e manter a pasta `docs/` sempre sincronizada com o código.

---

## 1. Antes de Começar Qualquer Tarefa (Leitura de Contexto)
Antes de planejar (`/plan`), criar novos arquivos ou sugerir alterações estruturais:
1. Consulte **`docs/catalog/auto_catalog.md`** para saber exatamente quais blocos, itens, modelos, texturas, receitas e traduções já existem ou estão pendentes.
2. Consulte **`docs/ROADMAP.md`** para verificar o escopo da versão atual e evitar *scope creep* (não implemente recursos do Backlog sem pedido explícito).
3. Consulte **`docs/ARCHITECTURE.md`** (se existir) para seguir as convenções de pacotes, registro, Capabilities, NBT e sincronização `Client <-> Server`.
4. **Não leia a pasta inteira do projeto à toa:** use o catálogo e buscas direcionadas para economizar tokens.

---

## 2. Regras de Desenvolvimento (Minecraft Forge)
- **Separação Client vs. Server:** Sempre valide `world.isRemote` em lógicas de `TileEntity`, eventos e pacotes de rede. Nunca chame classes de renderização (`net.minecraft.client.*`) em código comum sem `@SideOnly(Side.CLIENT)` ou proxy.
- **Performance (TPS):** Evite alocações desnecessárias de objetos dentro de métodos `update()` / `onUpdate()`.
- **Consistência de IDs:** Todo novo bloco ou item deve seguir estritamente o padrão `snake_case` em inglês no registro, nos JSONs (`blockstates`, `models`, `recipes`), nas texturas (`.png`) e nas chaves de tradução (`en_us.lang` e `pt_br.lang`).
- **Mudanças em NBT:** Ao refatorar `TileEntities` ou itens que salvam NBT, preserve a compatibilidade com mundos existentes sempre que possível ou sinalize explicitamente se houver quebra (*breaking change*).

---

## 3. Sincronização Automática (Ao Final de Cada Tarefa)
Sempre que adicionar, remover, renomear ou alterar um bloco, item, máquina, receita, textura, modelo JSON ou tradução:

1. **Atualize o Catálogo Automático:**
   Execute o script de sincronização na raiz do projeto:
   ```bash
   python scripts/sync_catalog.py
   ```
   *(Se o padrão de registro no Java mudar e o script deixar de detectar algum ID, atualize o `REGEX_REGISTRY_NAME` em `scripts/sync_catalog.py`.)*

   Em seguida, sincronize o Vault Obsidian de documentação (`docs/vault/`), conforme a skill `.agents/skills/cropmanager-docs-vault/SKILL.md`:
   ```bash
   python scripts/sync_docs_vault.py --check
   ```
   *(Rode **após** atualizar o CHANGELOG, pois a página 04 espelha esse arquivo.)*

2. **Atualize o `docs/CHANGELOG.md`:**
   Adicione uma entrada curta e objetiva na seção `[Unreleased]` usando apenas as categorias:
   - `Added` (novos recursos/itens/blocos)
   - `Changed` (alterações de comportamento/balanceamento/refatoração)
   - `Fixed` (correções de bugs/crashes)

3. **Atualize o `docs/ROADMAP.md`:**
   Marque a tarefa concluída (`[x]`) caso ela esteja listada no roadmap atual.

---

## 4. Higiene de Arquivos e Encerramento do Chat
- **Não edite nem dependa de pastas ignoradas** como `.local-archive/`, `referencia/`, `design_kit/` ou `build/` sem solicitação direta.
- Ao concluir a tarefa solicitada, entregue um **resumo curto (3 a 5 linhas)** listando:
  1. Arquivos criados/modificados;
  2. Se o `sync_catalog.py` foi executado;
  3. Qualquer pendência restante (ex: falta textura `.png` ou tradução `pt_br`).
- Esse formato permite encerrar/arquivar o chat imediatamente sem perder contexto para a próxima sessão.