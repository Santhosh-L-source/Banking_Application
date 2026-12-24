export interface User { id:number;name:string;emailId:string;role?:string; }
export interface AuthResponse extends User { token?:string|null; }
export type AccountType='SAVINGS'|'CURRENT';export type AccountStatus='ACTIVE'|'BLOCKED'|'CLOSED';
export interface BankAccount{id:number;userId:number;accountNumber:string;accountType:AccountType|string;balance:number;status:AccountStatus|string;createdAt:string;version?:number;}
export type TransactionType='DEPOSIT'|'WITHDRAW'|'TRANSFER';export type TransactionStatus='SUCCESS'|'PENDING'|'FAILED';
export interface BankTransaction{id:number;fromAccountId:number|null;toAccountId:number|null;amount:number;type:TransactionType|string;status:TransactionStatus|string;createdAt:string;}
export type AgentName='SUPERVISOR'|'ACCOUNT'|'TRANSACTION'|'FRAUD'|'FINANCIAL'|'SUPPORT';
export interface SourceReference{documentName:string;section:string;version:string;sourceReference:string;similarityScore:number;}
export interface AgentChatResponse{response:string;agentsUsed:string[];executionMode?:'TOOL_CALLING'|'RAG'|'HYBRID';sources?:SourceReference[];}
export interface AgentTimelineItem{agent:string;action:string;status:'completed'|'active';}
export interface ChatMessage{id:string;role:'user'|'assistant';content:string;agentsUsed?:string[];executionMode?:string;sources?:SourceReference[];timeline?:AgentTimelineItem[];timestamp:string;error?:boolean;retryPrompt?:string;}
export interface ConversationThread{id:string;title:string;accountId:number;messages:ChatMessage[];updatedAt:string;}
export interface FraudAlertItem{id:string;transactionId:number;severity:'HIGH'|'MEDIUM'|'LOW';title:string;description:string;amount:number;timestamp:string;reported?:boolean;}