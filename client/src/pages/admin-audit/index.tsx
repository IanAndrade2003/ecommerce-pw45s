import { useEffect, useState } from "react";
import { Navigate } from "react-router-dom";
import { Card } from "primereact/card";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { useAuth } from "@/context/hooks/use-auth";
import { api } from "@/lib/axios";

interface AuditEntry {
  id: number;
  operation: string;
  entityType: string;
  entityId?: number;
  username: string;
  details?: string;
  success: boolean;
  createdAt: string;
}

export const AdminAuditPage = () => {
  const { authenticatedUser } = useAuth();
  const isAdmin = authenticatedUser?.authorities?.some((item) => item.authority === "ROLE_ADMIN");
  const [entries, setEntries] = useState<AuditEntry[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!isAdmin) return;
    api.get("/admin/audit", { params: { page: 0, size: 100, sort: "createdAt,desc" } })
      .then((response) => setEntries(response.data.content))
      .finally(() => setLoading(false));
  }, [isAdmin]);

  if (!isAdmin) return <Navigate to="/" replace />;

  return (
    <div className="p-4">
      <Card title="Auditoria de operações">
        <DataTable value={entries} dataKey="id" loading={loading} paginator rows={15} emptyMessage="Nenhum registro encontrado." responsiveLayout="scroll">
          <Column field="createdAt" header="Data" body={(item: AuditEntry) => new Date(item.createdAt).toLocaleString("pt-BR")} />
          <Column field="username" header="Usuário" />
          <Column field="operation" header="Operação" />
          <Column field="entityType" header="Entidade" />
          <Column field="entityId" header="ID" />
          <Column field="details" header="Detalhes" />
          <Column field="success" header="Resultado" body={(item: AuditEntry) => item.success ? "Sucesso" : "Falha"} />
        </DataTable>
      </Card>
    </div>
  );
};
