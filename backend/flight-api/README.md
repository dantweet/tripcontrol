# lounge-flight-control-api

Servidor do Trip Control no Cloud Run (projeto `lounge-flight-control`, número `655957581949`, região `southamerica-east1`). O app chama só este servidor, e as chaves das APIs ficam no Secret Manager.

| Rota | O que faz |
|---|---|
| `GET /flight?airlineCode=G3&flightNumber=1405&date=2026-12-27` | Busca o voo na AeroDataBox (RapidAPI). |
| `GET /flight?...&withGate=1` | Faz a mesma busca e preenche `originGate` com o portão da FlightAware AeroAPI. Se a FlightAware não tiver o portão, usa o da AeroDataBox; se nenhuma tiver, fica `""`. |
| `GET /config-check` | Diz se as duas chaves estão configuradas, sem mostrar o valor. |
| `GET /health` | Verificação de funcionamento. |

O app pede `withGate=1` só nas consultas automáticas:
- 1 minuto antes de "Hora de ir para o aeroporto";
- 1 minuto antes de "Embarque aberto".

A busca do cadastro não usa o parâmetro, então não gasta consulta da FlightAware. A consulta na FlightAware espera no máximo 5 segundos e, se falhar, só deixa o portão vazio.

## Variáveis de ambiente

| Variável | Segredo no Secret Manager |
|---|---|
| `RAPID_API_KEY` | segredo que já estava configurado |
| `FLIGHTAWARE_API_KEY` | `flightaware_aeroapi` |

Nunca coloque as chaves no código, em `.env` versionado ou em logs.

## Testes

```powershell
npm ci
npm test
```

## Deploy

Rode os comandos a partir desta pasta.

1. Dê à conta de serviço do Cloud Run permissão de leitura no segredo. Faça isso uma vez só:

   ```powershell
   gcloud secrets add-iam-policy-binding flightaware_aeroapi --member="serviceAccount:lounge-flight-control-api@lounge-flight-control.iam.gserviceaccount.com" --project lounge-flight-control --role="roles/secretmanager.secretAccessor"
   ```

   Se o serviço usa outra conta, veja qual é com:

   ```powershell
   gcloud run services describe lounge-flight-control-api --region southamerica-east1 --format="value(spec.template.spec.serviceAccountName)"
   ```

2. Publique o servidor, ligando a variável ao segredo. A opção `--update-secrets` só acrescenta essa variável e mantém a `RAPID_API_KEY`:

   ```powershell
   gcloud run deploy lounge-flight-control-api --source . --project lounge-flight-control --region southamerica-east1 --update-secrets FLIGHTAWARE_API_KEY=flightaware_aeroapi:latest
   ```

3. Confira se as duas chaves aparecem como configuradas:

   ```powershell
   Invoke-RestMethod "https://lounge-flight-control-api-655957581949.southamerica-east1.run.app/config-check"
   ```
