# Plano de validação V720 (rede autorizada)

## Caminho candidato
O projeto https://github.com/dbuezas/a9-camera-ha-add-on fornece MJPEG, RTSP e snapshots de câmeras A9/V720 Naxclow. O autor informa suporte experimental para firmware recente desde 3.1.3, mas não valida todas as versões. O firmware específico de cada câmera deve ser conferido localmente. Não reutilizar tokens históricos, não desativar autenticação nem alterar a rede principal.

## Ordem de validação
1. Confirmar que cada câmera abre ao vivo no aplicativo oficial, anotar modelo e firmware, sem publicar identificadores ou credenciais.
2. Consultar o fabricante sobre SDK/API/RTSP/ONVIF documentados. Se disponíveis, preferir integração oficial.
3. Se for necessário testar a ponte aberta, usar uma única câmera própria em rede de laboratório isolada e configuração reversível. Seguir a documentação upstream, manter o restante das câmeras na rede original. Não expor portas de vídeo à internet.
4. Confirmar que a ponte lista a câmera; em seguida confirmar a URL MJPEG fornecida pela própria ponte. Verificar movimento real por pelo menos 60 segundos, sem depender de snapshots ou PCAP.
5. Abrir a mesma URL na Central Android (Adicionar ponte MJPEG local). Validar interrupção e reconexão e verificar que ausência de quadros não é apresentada como transmissão.
6. Se o teste funcionar, repetir para cada câmera; só depois integrar a grade simultânea e o cliente Windows. Testar 8/8.1/10/11 em equipamentos reais.
7. Se a ponte não reconhecer o equipamento, guardar log sanitizado (sem tokens, senhas, IP público ou identificadores) e consultar o mantenedor. Não presumir que versões antigas do protocolo sejam compatíveis.

## Critérios de conclusão
- Build e testes unitários aprovados.
- Vídeo de cada câmera real confirmado pelo proprietário.
- Três câmeras simultâneas e reconexão após interrupção.
- Sem exposição pública de streams ou credenciais.
- Pacotes instaláveis testados nas plataformas alvo.

O visualizador MJPEG é um cliente de ponte, não implementa autenticação proprietária V720. Não há vídeo real confirmado por CI.
