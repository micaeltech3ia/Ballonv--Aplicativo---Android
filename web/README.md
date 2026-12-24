# Balloon VR — Painel Web Responsivo (Vite + React JSX)

Painel operacional web idêntico ao aplicativo Android do tablet (`com.balloonvr.send`), construído com **React 18 + Vite (JSX)**, com suporte completo a telas responsivas (Desktop, Tablet e Smartphone), comunicação em tempo real via **Cloud Firestore** e **Firebase Realtime Database**, e compatibilidade estrita com os headsets Meta Quest.

---

## 🚀 Como Executar

### Opção 1: Clique Duplo no Windows (Recomendado)
Dê um duplo clique no arquivo [`abrir_painel.bat`](./abrir_painel.bat). Ele instalará as dependências automaticamente caso necessário (`npm install`) e iniciará o servidor Vite em `http://localhost:5173`.

### Opção 2: Via Terminal
No diretório `web/`, execute:
```bash
# 1. Instalar dependências:
npm install

# 2. Iniciar servidor de desenvolvimento Vite (HMR):
npm run dev

# 3. Compilar para produção:
npm run build
```
Acesse no navegador: **`http://localhost:5173`**

---

## 🛠️ Diagnóstico dos Erros Anteriores & Soluções Aplicadas

### 1. `Missing or insufficient permissions` no Firestore
- **Causa**: O script anterior tentava escutar as coleções `/devices` e `/arenas` antes de qualquer autenticação ser realizada. Caso as regras de segurança do Firestore exijam usuário logado (`request.auth != null`), a chamada falhava imediatamente no console.
- **Solução no React**:
  - Os listeners agora tratam erros de permissão graciosamente através do `DataContext`.
  - Foi adicionado um banner explicativo com 1 clique para ativar o **Modo Demonstração** caso as regras ainda não estejam publicadas no Firebase Console.
  - Se você deseja liberar leitura/escrita no Firestore durante a operação, configure suas regras no Firebase Console da seguinte forma:
    ```javascript
    rules_version = '2';
    service cloud.firestore {
      match /databases/{database}/documents {
        match /{document=**} {
          allow read, write: if request.auth != null; // ou 'if true;' para ambiente de testes fechado
        }
      }
    }
    ```

### 2. Erro 400 em `accounts:signInWithPassword` (Identity Toolkit)
- **Causa**: Ao selecionar a aba "Arena" e inserir um usuário como `operador_gramado` (que não contém `@`), o código chamava a API de Auth por e-mail do Firebase, retornando HTTP 400 (`INVALID_EMAIL`).
- **Solução no React**:
  - Na aba **Arena**, o sistema valida diretamente as credenciais cadastradas na arena (`operatorUsername` e `operatorPassword`), sem disparar requisições inválidas para a Identity Toolkit.
  - Na aba **BalloonVR (Admin)**, o formulário valida o formato de e-mail antes do disparo.

---

## 📱 Recursos & Paridade com o Android

| Recurso | App Android Tablet | Painel Web React |
| :--- | :---: | :---: |
| **Login Operador da Arena** | ✅ | ✅ |
| **Login Administrador Global (Auth)** | ✅ | ✅ |
| **Modo Demonstração (Mock)** | ❌ | ✅ |
| **Lembrar Credenciais** | ✅ | ✅ |
| **Visualização Executiva (Dashboard)** | ✅ | ✅ |
| **Gestão de Arenas (Criar, Editar, Excluir)** | ✅ | ✅ |
| **Comando INICIAR / PLAY individual** | ✅ | ✅ |
| **Comando PARAR / STOP individual** | ✅ | ✅ |
| **INICIAR TODOS (Coletivo)** | ✅ | ✅ |
| **PARAR TODOS (Coletivo)** | ✅ | ✅ |
| **Calibração de Altura (Criança / Jovem / Adulto)** | ✅ | ✅ |
| **Ajuste Fino de Altura (-30 cm a +30 cm)** | ✅ | ✅ |
| **Calibração Coletiva para a Arena** | ✅ | ✅ |
| **Vincular / Desvincular Óculos por Código** | ✅ | ✅ |
| **Exclusão de Óculos Fantasma (Offline)** | ✅ | ✅ |
| **Alternador de Balão (Ar Quente vs Criando Amigos)** | ✅ | ✅ |
| **Layout 100% Responsivo (Mobile, Tablet, Desktop)** | ✅ | ✅ |
