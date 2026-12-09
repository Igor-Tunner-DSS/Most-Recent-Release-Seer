# Most-Recent-Release-Seer
Uma API feita em Java + Spring Boot que permite verificar a versão mais recente de qualquer repositório público no Github, podendo escolher quantas versões são retornadas em ordem cronológica.

## Execução
Rode o arquivo `run.sh|run.bat` (dependendo do sistema operacional) para construir e executar a imagem docker (requer Docker instalado e rodando). Isso irá executar o frontend ou a ferramenta CLI.
Para mudar isto, modifique a seguinte linha no arquivo `/demo/pom.xml`:

```
<configuration>
  <!-- <mainClass>com.seer.service.SOAPServer</mainClass> -->
  <mainClass>com.seer.Main</mainClass> 
</configuration>
```
A linha `<mainClass>com.seer.service.SOAPServer</mainClass>` roda o servidor e o frontend. A linha `<mainClass>com.seer.Main</mainClass>` roda a ferramenta CLI sem expor o servidor. Comente a linha adequada para inicializar o serviço respectivo.
