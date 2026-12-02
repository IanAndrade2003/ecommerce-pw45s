import { useCallback, useEffect, useRef, useState } from "react";
import { Navigate } from "react-router-dom";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { Dropdown } from "primereact/dropdown";
import { Tag } from "primereact/tag";
import { Toast } from "primereact/toast";
import { useAuth } from "@/context/hooks/use-auth";
import { api } from "@/lib/axios";

type Role = "ADMIN" | "OPERADOR" | "VISUALIZADOR";

interface AdminUser {
  id: number;
  username: string;
  displayName: string;
  role: Role | null;
  enabled: boolean;
}

const roleOptions = [
  { label: "Administrador", value: "ADMIN" },
  { label: "Operador", value: "OPERADOR" },
  { label: "Visualizador", value: "VISUALIZADOR" },
];

export const AdminUsersPage = () => {
  const { authenticatedUser } = useAuth();
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [loading, setLoading] = useState(true);
  const [savingId, setSavingId] = useState<number | null>(null);
  const toast = useRef<Toast>(null);
  const isAdmin = authenticatedUser?.authorities?.some(
    (authority) => authority.authority === "ROLE_ADMIN"
  );

  const loadUsers = useCallback(async () => {
    setLoading(true);
    try {
      const response = await api.get<AdminUser[]>("/admin/users");
      setUsers(response.data);
    } catch {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: "Não foi possível carregar os usuários.",
        life: 3500,
      });
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (isAdmin) {
      void loadUsers();
    }
  }, [isAdmin, loadUsers]);

  const updateUser = async (user: AdminUser, enabled: boolean) => {
    if (enabled && !user.role) {
      toast.current?.show({
        severity: "warn",
        summary: "Perfil necessário",
        detail: "Selecione um perfil antes de ativar o usuário.",
        life: 3500,
      });
      return;
    }

    setSavingId(user.id);
    try {
      const response = await api.put<AdminUser>(`/admin/users/${user.id}/access`, {
        enabled,
        role: user.role,
      });
      setUsers((current) =>
        current.map((item) => item.id === user.id ? response.data : item)
      );
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Permissões atualizadas.",
        life: 3000,
      });
    } catch {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: "Não foi possível atualizar as permissões.",
        life: 3500,
      });
    } finally {
      setSavingId(null);
    }
  };

  const updateRole = (userId: number, role: Role) => {
    setUsers((current) =>
      current.map((item) => item.id === userId ? { ...item, role } : item)
    );
  };

  if (!isAdmin) {
    return <Navigate to="/" replace />;
  }

  return (
    <div className="p-4">
      <Toast ref={toast} />
      <Card title="Gerenciamento de usuários">
        <p className="mt-0 mb-4">
          Ative ou desative contas e defina o perfil de acesso de cada usuário.
        </p>
        <DataTable
          value={users}
          dataKey="id"
          loading={loading}
          paginator
          rows={10}
          emptyMessage="Nenhum usuário cadastrado."
          responsiveLayout="scroll"
        >
          <Column field="displayName" header="Nome" />
          <Column field="username" header="Usuário" />
          <Column
            header="Perfil"
            body={(user: AdminUser) => (
              <Dropdown
                value={user.role}
                options={roleOptions}
                onChange={(event) => updateRole(user.id, event.value as Role)}
                placeholder="Selecione"
                disabled={savingId === user.id}
                className="w-full"
              />
            )}
          />
          <Column
            header="Situação"
            body={(user: AdminUser) => (
              <Tag
                value={user.enabled ? "Ativo" : "Inativo"}
                severity={user.enabled ? "success" : "warning"}
              />
            )}
          />
          <Column
            header="Ação"
            body={(user: AdminUser) => (
              <div className="flex gap-2">
                <Button
                  label="Salvar perfil"
                  icon="pi pi-save"
                  size="small"
                  outlined
                  disabled={savingId === user.id || !user.role}
                  loading={savingId === user.id}
                  onClick={() => void updateUser(user, user.enabled)}
                />
                <Button
                  label={user.enabled ? "Desativar" : "Ativar"}
                  icon={user.enabled ? "pi pi-lock" : "pi pi-check"}
                  severity={user.enabled ? "danger" : "success"}
                  size="small"
                  loading={savingId === user.id}
                  onClick={() => void updateUser(user, !user.enabled)}
                />
              </div>
            )}
          />
        </DataTable>
      </Card>
    </div>
  );
};
