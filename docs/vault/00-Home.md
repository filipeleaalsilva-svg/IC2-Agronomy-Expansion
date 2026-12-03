---
title: "IC2: Agronomy Expansion — Documentação Viva"
version: "0.5.0-alpha12"
updated: "03/12/2026 09:08"
tags: [home, cropmanager, documentacao]
---

# IC2: Agronomy Expansion (`cropmanager`)

> **Versão:** `0.5.0-alpha12` · **Minecraft:** `1.12.2` (Forge / Cleanroom) · **IC2 Experimental:** `2.8.222-ex112`  
> **Última sincronização automática:** 03/12/2026 09:08

Bem-vindo ao **Vault de Documentação Viva** do **IC2: Agronomy Expansion**. Todas as páginas abaixo são geradas e sincronizadas automaticamente a partir do código-fonte, traduções, texturas PNG, suítes de teste e changelog.

---

## Resumo do Projeto

| Métrica | Quantidade | Página |
| :--- | :---: | :--- |
| **Itens** | 40 | [[01a-Itens]] |
| **Blocos** | 86 | [[01b-Blocos]] |
| **Estruturas / Multiblocos** | 8 | [[01c-Estruturas]] |
| **Cultivos Customizados IC2** | 18 | [[01d-Cultivos]] |
| **Classes Java Implementadas** | 194 | [[02-Implementacoes]] |
| **Suítes JUnit / Testes Unitários** | 72 suítes / 450 testes | [[03-Testes]] |
| **Classes de Runtime Test (Cleanroom)** | 16 | [[03-Testes]] |
| **PNGs Sincronizados no Vault** | 144 | `docs/vault/assets/` |

---

## Navegação Principal

1. **[[01-Catalogo-Geral|Página 1 — Catálogo Completo (Itens, Blocos, Estruturas e Cultivos)]]**
   - [[01a-Itens|Itens (40)]]
   - [[01b-Blocos|Blocos (86)]]
   - [[01c-Estruturas|Estruturas e Multiblocos (8)]]
   - [[01d-Cultivos|Cultivos Customizados IC2 (18)]]
2. **[[02-Implementacoes|Página 2 — Implementações e Arquitetura]]**
3. **[[03-Testes|Página 3 — Lista de Testes Existentes]]**
4. **[[04-Changelog|Página 4 — Changelog]]**

---

## Atualização Contínua

Sempre que qualquer item, bloco, estrutura, implementação ou teste for alterado, execute:

```bash
python scripts/sync_catalog.py
python scripts/sync_docs_vault.py --check
```

Consulte a skill obrigatória `.agents/skills/cropmanager-docs-vault/SKILL.md` para o checklist completo de manutenção desta documentação.
