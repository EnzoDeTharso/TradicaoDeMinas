# Tradição de Minas Gerais — PDM

Projeto Android original em Kotlin com Jetpack Compose, Material 3 e Firebase Cloud Firestore. Arquitetura MVVM enxuta.

## Abrir no Android Studio (Windows)

1. Extraia este projeto e abra a pasta **TradicaoDeMinas** (a que contém settings.gradle.kts).
2. Utilize JDK 17 ou 21 no Gradle JDK e instale o Android SDK API 35 no SDK Manager.
3. O projeto utiliza AGP 8.9.2, Gradle 8.11.1 e Kotlin 2.1.20. Aguarde a sincronização.
4. Configure o Firebase conforme os próximos passos, sincronize novamente e execute no emulador/celular.

## Configuração do Firebase (obrigatória)

Não há arquivo de configuração de terceiros neste projeto. A aplicação precisa de um projeto Firebase próprio:

1. Entre em https://console.firebase.google.com/ e crie um projeto.
2. Adicione um aplicativo Android com o nome de pacote **br.com.tradicaodeminas.app**.
3. Baixe o arquivo `google-services.json` e coloque-o em **app/google-services.json**. Não altere o nome.
4. Em **Authentication > Sign-in method**, habilite o provedor **Anonymous / Anônimo**.
5. Em **Firestore Database**, crie o banco de dados padrão. Na aba **Rules / Regras**, substitua as regras pelas do arquivo `firestore.rules` que acompanha este projeto e publique-as. Não use regras públicas de teste.
6. Sincronize o Gradle e execute o app. O arquivo google-services.json é detectado automaticamente no próximo build.
7. Ao abrir, o Firebase autentica anonimamente a instalação e carrega os documentos. Se o projeto estiver sem configuração ou sem internet, uma mensagem orienta a reconexão.

Os dados de teste são privados para o UID anônimo da instalação; o professor pode instalar o APK em outro dispositivo e realizar seus próprios testes em um banco inicialmente vazio. Desinstalar o app ou apagar seus dados locais pode perder a sessão e o acesso aos registros existentes. Não é um sistema multiusuário de produção com contas persistentes entre dispositivos.

## Arquitetura

Todos os arquivos Kotlin estão em app/src/main/java/br/com/tradicaodeminas/app:
- **Modelos.kt:** Unidade, PaoDeQueijo, validações e relatório (cálculos).
- **Repositorio.kt:** conexão, autenticação, CRUD e transações Firestore.
- **ProducaoViewModel.kt:** estado, ações, mensagens de erro/sucesso.
- **MainActivity.kt:** Activity, tema, navegação e confirmação das exclusões.
- **Listas.kt:** listas, busca, cartões de informações.
- **Formularios.kt:** cadastro e edição dos dois tipos de dados.
- **Relatorios.kt:** todos os indicadores pedidos.

## Coleções

```
usuarios/{uid}/unidades/{idUnidade}
  idUnidade, cidade, funcionarios, producaoDiaria
  quantidadePaes, excluindo

usuarios/{uid}/paesDeQueijo/{idPaoDeQueijo}
  idPaoDeQueijo, nome, tipo, aroma, aparencia,
  formato, sabor, preco, fkIdUnidade
```

O ID é gerado pelo Firestore; os nomes dos campos indicam a relação do enunciado.
`quantidadePaes` e `excluindo` são campos internos para garantir a integridade nas operações da aplicação. Nas transações, o vínculo da filial é verificado e o contador é alterado junto com o produto, inclusive quando ele troca de unidade. Ao excluir uma unidade, primeiro bloqueia-se o vínculo, então os produtos são removidos (cada produto e contador em uma transação); só depois de confirmar ausência de produtos e contador zero a unidade é excluída. Se houver interrupção, a unidade permanece marcada como exclusão pendente e pode ser excluída novamente. Não modifique os documentos ou contadores manualmente no Console, pois as regras e a lógica da aplicação presumem o uso do CRUD.

## Roteiro de testes

1. Crie as unidades Uberaba (10 funcionários, 30 kg/dia), Araxá (5, 60 kg/dia) e Uberlândia (20, 100 kg/dia).
2. Na tela Pães de queijo adicione os produtos:

| Nome | Tipo | Aroma | Aparência | Formato | Sabor | Preço | Unidade |
|---|---|---:|---:|---:|---:|---:|---|
| Original | Tradicional | 5 | 1 | 4 | 3 | 15,00 | Uberaba |
| Recheado | Com requeijão | 4 | 2 | 4 | 5 | 20,00 | Uberaba |
| Linguiça | Com linguiça suína | 5 | 2 | 4 | 4 | 20,00 | Araxá |
| Mini | Tradicional | 3 | 5 | 4 | 1 | 10,00 | Araxá |

3. Em Relatórios, confira: 3 unidades e 4 produtos; mais caros Recheado e Linguiça empatados; sabor: Recheado, Linguiça, Original, Mini; preço médio de Uberaba R$ 17,50, Araxá R$ 15,00 e Uberlândia sem produtos; aromas máximos Original e Linguiça; unidade com mais produtos de aparência ruim Uberaba (dois) e seus dados.
4. Teste atualizar uma unidade, mudar o preço e transferir um produto de filial. Confira a tela e o Firestore.
5. Tente cadastrar campos vazios, funcionários zero, produção negativa, preço zero ou sem nota/tipo/unidade. O app deve bloquear.
6. Exclua um produto e confira o total. Exclua a unidade Uberaba. Todos os produtos ainda vinculados a ela devem desaparecer, sem afetar os produtos das demais.
7. Feche e reabra o app. Os registros devem continuar no Firestore, associados à sessão anônima.

Há testes JUnit para as validações e cálculos no diretório app/src/test.

Execute os testes e gere o APK pelo terminal do Android Studio:
```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```
O APK estará em `app/build/outputs/apk/debug/app-debug.apk`. O teste de conexão e de CRUD no Firebase precisa ser feito com o projeto configurado.

## Empacotamento exigido pelo professor

Depois de testar a versão com o Firebase configurado, crie uma pasta de entrega com:
- a pasta TradicaoDeMinas contendo os arquivos do projeto (incluindo o google-services.json próprio);
- o APK gerado e testado.

No WinRAR, use **Adicionar para arquivo...**, formato **RAR**, escolha a senha **159** e marque a opção de criptografar nomes de arquivo se desejar. Não use ZIP renomeado para RAR. Envie ao drive, autorize edição para jefferson@iftm.edu.br e mande o link conforme o enunciado.
