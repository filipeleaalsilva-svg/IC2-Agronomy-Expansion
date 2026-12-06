# Estoque inicial e primeiras automações

## O que guardar primeiro

Metas sugeridas para uma base de uma pessoa com um canteiro de cruzamento e uma área de produção. As quantidades desta tabela são reservas de trabalho. As receitas exatas aparecem mais abaixo.

| Recurso                   |                                              Meta inicial | Em que você vai gastar                                                                                                                |
| ------------------------- | --------------------------------------------------------: | ------------------------------------------------------------------------------------------------------------------------------------- |
| Madeira                   |                                                32 troncos | Estacas de cultivo, baús, composteira e colmeia. Guarde parte em troncos.                                                             |
| Ferro                     |                                               64 lingotes | Funis, baldes, tesoura, placas e máquinas. Faça placas conforme a receita para manter lingotes disponíveis.                           |
| Cobre, estanho e borracha |                     32 cobres, 16 estanhos e 32 borrachas | Rede elétrica e componentes do IC2. Quando começar a genética metálica, separe também 1 bloco de cobre e 1 de estanho para o subsolo. |
| Redstone e circuitos      |                              32 pós e 3 circuitos básicos | Sonda e máquinas. Um circuito vai no Crop Manager e dois no analisador.                                                               |
| Pedra, vidro e iluminação |                     64 pedregulhos, 32 vidros e 16 tochas | Fornalhas, construção e canteiro iluminado. A meta de vidro já cobre o teto da estufa mínima.                                         |
| Água e ferramentas        |               Fonte renovável de água, 1 balde e 1 enxada | Preparar a terra e repor água. Separe a água do canteiro do futuro circuito de biogás.                                                |
| Crop Sticks do IC2        |                                        32 estacas prontas | Um cruzamento com quatro pais consome 6 na montagem. Guarde as restantes para rearmar centros e abrir novos canteiros.                |
| Plantas iniciais          | 4 de cada entre sementes de trigo, cenoura, batata e cana | Montar mais de um par sem desmontar o primeiro. Guarde também dentes-de-leão para genética e colmeia.                                 |
| Armazenamento             |                                          4 baús e 2 funis | Separe materiais, genética de reserva, sementes para análise e produtos de colheita.                                                  |

**A reserva mais importante é uma segunda cópia de cada linhagem rara.** Assim que tiver duas Seed Bags da mesma espécie, plante uma e guarde a outra identificada. Mantenha os melhores pais fora da área de colheita automática para que permaneçam maduros. O [guia de cruzamentos e colheitas](06-Guia%20de%20cruzamentos%20e%20colheitas.md) indica quais pais e subsolos reservar.

## Automações em ordem de montagem

| Quando montar | Montagem | Como saber se funciona |
|---|---|---|
| Quando já tiver dois pais maduros | **Polinização:** coloque estacas duplas vazias no centro, pais em estacas simples nos lados e uma Colmeia Polinizadora próxima. A colmeia custa 6 tábuas e 3 flores amarelas. Funciona sem pó; carregada com Pó Mutagênico, pulsa três vezes mais frequentemente na configuração padrão. | Uma muda aparece no centro. Recolha e rearme o centro. A colmeia acelera essa etapa; a escolha de quais sementes guardar continua com você. |
| Quando a saída manual começar a encher um baú | **Colheita:** alimente o Crop Manager básico com EU, habilite a colheita e deixe as plantas de produção dentro da área atendida. Ponha um funil sob a máquina apontando para o baú de produtos. | Acompanhe uma planta madura. O produto deve chegar ao baú e a planta rebrotar. Se parar, confira EU, alcance e espaço de saída. |
| Quando acumular Seed Bags | **Análise:** baú de sementes para analisar → funil apontando para o Seed Analyzer → funil inferior apontando para outro baú. Forneça EU ao analisador. | Teste com uma semente. A automação insere no slot de entrada e extrai apenas do slot de saída. Separe o baú das analisadas para facilitar a seleção por GR, Gain e Resistência. |
| Quando já tiver produção de biogás | **Calor:** tanque de biogás → transporte de fluido → queimador → tubo térmico → aquecedor na parede, com a grade voltada para dentro. Mantenha a porta fechada. | Confirme o consumo de gás e pelo menos 50% de calor antes de depender da estufa para amadurecer ósmio, ardite ou cobalto. |

### O que separar para cada máquina

- **Crop Manager básico:** 4 placas de ferro, 1 circuito básico, 2 Sprinklers Mk1, 1 funil e 1 baú. O funil e o baú usados na receita são consumidos. Reserve outro conjunto para retirar a produção.
- **Seed Analyzer:** 4 lingotes de ferro, 1 vidro, 2 circuitos básicos, 1 Cropnalyzer e 1 redstone. Reserve também a fonte de EU e os cabos.
- **Ferramenta de Cruzamento:** 1 tesoura e 2 Crop Sticks. Carregue estacas extras na ferramenta para rearmar o ponto depois de colher.
- **Sonda Agrícola:** 2 lingotes de ferro, 1 vidro, 1 circuito básico e 1 redstone. Se quiser a sonda além do gerente e do analisador, planeje um quarto circuito.

## Reserva para a primeira estufa

Para uma estufa externa de **5 × 5 × 4**, o teto consome **25 blocos de Vidro de Estufa**. Use blocos inteiros de pedra nas paredes para economizar vidro. A lista abaixo cobre o teto e a linha de calor, com um tubo entre o queimador e o aquecedor.

| Lote | Insumos | Destino |
|---|---|---|
| 32 Vidros de Estufa | 32 vidros comuns + 4 lingotes de ferro | 25 no teto, 1 no aquecedor e 6 de sobra |
| 8 Tubos Térmicos | 8 lingotes de ferro + 1 condutor de calor do IC2 | 1 no queimador, 1 no aquecedor, 1 na ligação externa e 5 de sobra |
| 1 aquecedor + 1 queimador | Mais 9 lingotes de ferro + 1 fornalha, além do vidro e dos tubos acima | Aquecedor embutido na parede e queimador abastecido do lado de fora |

**Total da parte térmica e do teto:** 21 lingotes de ferro, 32 vidros comuns, 1 condutor de calor e 1 fornalha. Separe à parte piso, paredes, porta, combustível e transporte de biogás. Para cada planta de ardite ou cobalto, reserve 1 netherrack logo abaixo da terra arada e o lingote para o primeiro plantio. Para ósmio, reserve 1 bloco de ósmio sob a terra e 1 lingote para plantar.

## Quando repor ou expandir

- **Menos de 8 estacas:** faça outro lote antes da próxima rodada de cruzamentos.
- **Última semente de uma linhagem:** interrompa o uso dela como insumo até ter uma cópia guardada.
- **Baú de produtos quase cheio:** amplie a saída antes de aumentar a área de cultivo. Mais plantas não resolvem uma saída bloqueada.
- **Calor caindo mesmo com a porta fechada:** confira combustível, orientação do queimador e integridade do teto antes de fabricar outra máquina.

As receitas são as registradas pelo Crop Manager. Se o seu modpack alterar crafts, confira no JEI/HEI antes de transformar todo o estoque em componentes.
