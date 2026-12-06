# Revisão da alpha13 · 4 de dezembro de 2026

[[00-Home]] · [[01c-Estruturas]] · [[03-Testes]]

O projeto passou a usar o nome de pasta `IC2 Agronomy Expanded`. O histórico anterior a essa mudança usa `Crop Manager`. A revisão partiu do commit `e857cf8` e incluiu as alterações locais e os arquivos novos da alpha13.

## Reservatórios

- O Reservatório Agrícola usa uma classe própria de controlador. A regra de rotação da chave IC2 só reconhecia os controladores que implementam `StorageMultiblock`. Girar a frente de uma torre formada invalidava a estrutura. A chave agora permite girar o reservatório desmontado e preserva a orientação da torre formada.
- A remoção do reservatório pela chave antiga do IC2 e a colheita normal do Forge usam caminhos diferentes. A proteção agora também cobre o reservatório quando a chave antiga está apenas na mão secundária. Isso evita emitir um item com o conteúdo do tanque enquanto seu controlador continua no mundo. A suíte `MachineWrenchTest` verifica a rotação. O teste em mundo usa a chave elétrica real do IC2 nas duas mãos e verifica quando a remoção é permitida.
- O teste em mundo ainda esperava os limites anteriores. `RuntimeChecks.agriculturalReservoirFormation` passa a exigir 64.000 mB por tanque, 192.000 com quatro expansões e 96.000 para uma torre legada de seis camadas. O cenário retira as expansões com 80.000 mB armazenados e verifica que o excesso permanece disponível. Também verifica a reserva de 25%, agora equivalente a 16.000 mB no tanque básico.
- O tooltip de expansão compartilhado pelos tanques industrial e de combustível informava um ganho fixo de 32.000 mB. Como os dois tanques usam configurações independentes, as traduções agora informam o limite comum de oito módulos. O medidor da interface mostra a capacidade efetiva.

## Gerador a biogás

- No Forge, um gerador girado em direção a um cabo já instalado formava a estrutura, aceitava biogás e deixava o CESU sem energia. O teste de regressão registrou essa falha antes da correção. Após uma rotação autorizada e bem-sucedida no servidor, o controlador agora solicita ao IC2 que recalcule suas conexões, removendo e registrando novamente a fonte na EnergyNet.
- A interface informava capacidade de 1.024 EU mesmo quando o gerador acumulava 2.048 EU. As duas traduções recebem o limite diretamente do controlador. O teste unitário enche a reserva e verifica a energia sincronizada para a interface.

## Modelos, texturas e documentação

- O gerador do tema escuro usava o nome da alpha11 em todas as execuções sem argumento. Ele agora lê a versão em `build.gradle`. A geração produziu 13 interfaces claras e 13 escuras para a alpha13.
- O catálogo do vault descrevia um gerador a biogás oco de 25 carcaças, enquanto o guia antigo falava em 29. O sincronizador passa a descrever a estrutura preenchida com 44 carcaças e um controlador, medindo 3 de largura × 5 de profundidade × 3 de altura. As três flanges recebem biogás e a frente fornece até 64 EU/t no tier 2. O catálogo também passa a indicar o limite de quatro expansões do reservatório agrícola.

## Arquivos desta revisão

| Área | Arquivos criados ou modificados nesta revisão |
| --- | --- |
| Chave e energia | `MachineWrench.java`, `AgriculturalMachineBlock.java`, `BiogasGeneratorTile.java`, `AgriculturalMachineGui.java` |
| Traduções | `en_us.lang` e `pt_br.lang` |
| Testes | `MachineWrenchTest.java`, `BiogasGeneratorTest.java`, `src/runtimeTest/java/br/cropmanager/RuntimeChecks.java` |
| Geração | `scripts/asset_gen/generate_gui_textures.py` e `scripts/sync_docs_vault.py` |
| Vault | Esta nota, a página inicial, o catálogo e seus quatro índices, as páginas de implementações, testes e changelog, e as imagens de catálogo correspondentes em `assets/` |

Os arquivos Java de produção ficam em `src/main/java/br/cropmanager/`. As suítes JUnit ficam em `src/test/java/br/cropmanager/`. Os idiomas ficam em `src/main/resources/assets/cropmanager/lang/`. A revisão também examinou as mudanças locais em receitas por Ore Dictionary, no Monitor, no cabo híbrido, nas carcaças e nos modelos da linha Weed-EX. Essas mudanças já estavam na árvore de trabalho.

## Evidências de validação

| Verificação | Resultado observado |
| --- | --- |
| G1 — assets e modelos | `AssetIntegrityTest` passou. O verificador do JAR encontrou 86 blockstates ativos, 366 modelos JSON e 459 sprites. |
| G2 — texturas | As 18 texturas de bloco novas têm 16×16 pixels em RGBA de 8 bits. O pacote escuro foi regenerado para a alpha13. |
| G3 — traduções | 1.257 chaves correspondentes em inglês e português, verificadas no JAR. |
| G4 — configuração e persistência | `ManagerConfigTest`, `PersistenceTest` e as suítes de máquinas passaram. Os cenários cobrem limites, NaN, NBT, permissões de edição e preservação de fluido. |
| G5 — compilação e testes | Gradle concluiu `test`, `sourcesJar`, `jar`, `reobfJar` e `reobfRuntimeTests` com saída 0. O XML do JUnit registra 490 testes em 80 suítes, com 0 falhas, 0 erros e 0 ignorados. |
| G6 — compatibilidade | `CleanroomCompatibilityTest` passou. O JAR contém 404 classes Java com bytecode 52, compatível com Java 8. |
| Forge 1.12.2 / Java 8 | 362 verificações no servidor. O CESU recebeu energia depois da rotação do gerador, pelo cabo instalado antes dela. |
| CleanroomMC 0.6.11-alpha / Java 25 | 362 verificações no servidor dedicado, inclusive a entrega de EU pela nova frente e a persistência após recarga do chunk. |

O catálogo de testes contava 487 porque ignorava um método com `@SuppressWarnings` entre `@Test` e a assinatura. O sincronizador agora conta a anotação de teste. O total no vault coincide com o XML do JUnit.

As regressões da chave e dos controladores abrangem os arquétipos A e B. A geração de EU e o sincronismo da máquina cobrem o comportamento energético do arquétipo C. As alterações de aparência ainda pedem inspeção no cliente, em especial o ventilador do gerador, os modelos de armazenamento, o sintetizador de Weed-EX e a interface do cabo híbrido nos temas claro e escuro.

O artefato validado é `IC2-Agronomy-Expansion-0.5.0-alpha13.jar`, com SHA-256 `1f670aa01877efe151d919cbbfcc9691e9c95aea587e5471e9e3e45c4038eff7`. Os logs desta execução estão em `build/review-final.log`, `build/review-final-cleanroom.log` e `build/ssn-biogas-cleanroom.log`.
