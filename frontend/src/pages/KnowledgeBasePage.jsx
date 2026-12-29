import { useCallback, useEffect, useRef, useState } from 'react';
import { apiClient } from '@/api/client';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/Badge';
import { Input } from '@/components/ui/Input';
const categories = ['ACCOUNT', 'TRANSACTION', 'SUPPORT', 'FRAUD', 'FINANCIAL', 'SECURITY'];
export function KnowledgeBasePage() {
    const [docs, setDocs] = useState([]), [search, setSearch] = useState(''), [category, setCategory] = useState(''), [file, setFile] = useState(null), [version, setVersion] = useState('1.0'), [uploadCategory, setUploadCategory] = useState('SUPPORT'), [busy, setBusy] = useState(false), [error, setError] = useState(''), [versionOf, setVersionOf] = useState(null);
    const filePicker = useRef(null);
    const load = useCallback(async () => { setBusy(true); try {
        const { data } = await apiClient.get('/api/rag/documents', { params: { search, category, page: 0, size: 50 } });
        setDocs(data.content);
    }
    catch {
        setError('Knowledge service is unavailable.');
    }
    finally {
        setBusy(false);
    } }, [search, category]);
    useEffect(() => { void load(); }, [load]);
    const upload = async () => { if (!file)
        return; setBusy(true); setError(''); try {
        const body = new FormData();
        body.append('file', file);
        body.append('category', uploadCategory);
        body.append('classification', 'PUBLIC');
        body.append('version', version);
        body.append('effectiveDate', new Date().toISOString().slice(0, 10));
        if (versionOf)
            body.append('documentId', versionOf);
        await apiClient.post('/api/rag/documents', body, { headers: { 'Content-Type': 'multipart/form-data' } });
        setFile(null);
        setVersionOf(null);
        await load();
    }
    catch {
        setError('Upload rejected. Check file type, version and service status.');
    }
    finally {
        setBusy(false);
    } };
    const action = async (id, type) => { setBusy(true); setError(''); try {
        if (type === 'delete')
            await apiClient.delete('/api/rag/documents/' + id);
        else
            await apiClient.post('/api/rag/documents/' + id + '/reindex');
        await load();
    }
    catch {
        setError('Action failed. Check document state and service status.');
    }
    finally {
        setBusy(false);
    } };
    const retrieve = async () => { const query = window.prompt('Enter a knowledge question to test retrieval'); if (!query?.trim())
        return; try {
        const { data } = await apiClient.post('/api/rag/documents/retrieve-test', { query, categories: category ? [category] : [] });
        window.alert(JSON.stringify(data, null, 2));
    }
    catch {
        setError('Retrieval test is unavailable.');
    } };
    const newVersion = (doc) => { setVersionOf(doc.id); setUploadCategory(doc.category); setVersion((doc.versions[0]?.version ?? '1.0') + '-next'); filePicker.current?.click(); };
    return <div className="space-y-5"><div><h1 className="text-2xl font-bold">Knowledge Base</h1><p className="text-sm text-muted-foreground">Manage public demonstration documents and indexing status.</p></div>
 <Card><CardHeader><CardTitle>Upload a policy</CardTitle></CardHeader><CardContent className="space-y-3"><label htmlFor="knowledge-file" onDragOver={e => e.preventDefault()} onDrop={e => { e.preventDefault(); setFile(e.dataTransfer.files[0] ?? null); }} className="flex min-h-24 cursor-pointer flex-col items-center justify-center rounded-lg border border-dashed p-4 text-sm"><span>{file ? file.name : 'Drop PDF, TXT, Markdown or DOCX here, or choose a file'}{versionOf ? ' · new document version' : ''}</span><input ref={filePicker} id="knowledge-file" type="file" accept=".pdf,.txt,.md,.docx" className="sr-only" onChange={e => setFile(e.target.files?.[0] ?? null)}/></label><div className="flex flex-wrap gap-2"><select aria-label="Document category" className="h-10 rounded-md border bg-card px-3" value={uploadCategory} onChange={e => setUploadCategory(e.target.value)}>{categories.map(c => <option key={c}>{c}</option>)}</select><Input aria-label="Policy version" value={version} onChange={e => setVersion(e.target.value)} className="max-w-36"/><Button disabled={busy || !file} onClick={upload}>Upload</Button><Button variant="outline" disabled={busy} onClick={retrieve}>Test retrieval</Button></div></CardContent></Card>
 <div className="flex flex-wrap gap-2"><Input aria-label="Search documents" placeholder="Search documents" value={search} onChange={e => setSearch(e.target.value)} className="max-w-sm"/><select aria-label="Filter category" className="h-10 rounded-md border bg-card px-3" value={category} onChange={e => setCategory(e.target.value)}><option value="">All categories</option>{categories.map(c => <option key={c}>{c}</option>)}</select></div>{error && <p role="alert" className="text-sm text-destructive">{error}</p>}
 <div className="space-y-3">{docs.map(d => <Card key={d.id}><CardContent className="flex flex-col justify-between gap-3 pt-5 sm:flex-row sm:items-center"><div><p className="font-medium">{d.name}</p><p className="text-xs text-muted-foreground">{d.category} · {d.classification}</p><div className="mt-2 flex flex-wrap gap-2">{d.versions.map(v => <Badge key={v.id} variant={v.status === 'INDEXED' ? 'success' : v.status === 'FAILED' ? 'danger' : 'warning'}>{v.version} · {v.status} · {v.chunkCount} chunks{v.active ? ' · active' : ''}</Badge>)}</div></div><div className="flex flex-wrap gap-2"><Button variant="outline" size="sm" disabled={busy || !d.versions.some(v => v.status === 'INDEXED')} onClick={() => action(d.id, 'reindex')}>Re-index</Button><Button variant="outline" size="sm" disabled={busy} onClick={() => newVersion(d)}>New version</Button><Button variant="outline" size="sm" disabled={busy} onClick={() => action(d.id, 'delete')}>Delete</Button></div></CardContent></Card>)}{!busy && docs.length === 0 && <p className="py-6 text-center text-sm text-muted-foreground">No documents found.</p>}</div></div>;
}
