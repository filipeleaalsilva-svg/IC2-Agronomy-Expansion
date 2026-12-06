# Limpeza da pasta build

Em 4 de dezembro de 2026, a limpeza de `build/` removeu 21.846 arquivos gerados e liberou aproximadamente 1,50 GiB, considerando a soma dos tamanhos dos arquivos.

| Medida | Antes | Depois |
| --- | ---: | ---: |
| Arquivos | 22.256 | 410 |
| Bytes | 1.649.038.206 | 34.198.119 |

Foram removidos os intermediários de compilação e descompilação do Gradle e do RetroFuturaGradle, relatórios antigos de testes, logs soltos e instâncias temporárias de Forge e Cleanroom. Essas instâncias continham cópias do servidor, bibliotecas, mods e mundos usados nas validações anteriores.

Os 13 JARs em `build/libs/` foram preservados, incluindo versões anteriores usadas na documentação de publicação. Os hashes SHA-256 de todos eles coincidiram antes e depois da limpeza. A instância `build/cleanroom-smoke/` também foi mantida com a configuração e o aceite da EULA usados pelo script de teste.

Modelos exportados, pacotes de recursos, capturas de tela, scripts locais e arquivos de recuperação foram mantidos quando poderiam servir de referência ou ser a única cópia.

A verificação incluiu a contagem final, a comparação dos JARs e a confirmação de que o Git não rastreava arquivos em `build/`. Como a manutenção só removeu saídas locais, Gradle e JUnit não foram executados. A próxima compilação precisará regenerar os intermediários.
