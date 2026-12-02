import { useEffect, useState } from "react";
import { Navigate } from "react-router-dom";
import { Card } from "primereact/card";
import { ProgressBar } from "primereact/progressbar";
import { useAuth } from "@/context/hooks/use-auth";
import { api } from "@/lib/axios";

type OrderStatus = "AGUARDANDO_PAGAMENTO" | "PAGO" | "EM_SEPARACAO" | "EM_TRANSPORTE" | "ENTREGUE" | "CANCELADO";
interface DashboardData {
  totalOrders: number;
  ordersByStatus: Record<OrderStatus, number>;
  monthlySales: { month: string; total: number }[];
}

const labels: Record<OrderStatus, string> = {
  AGUARDANDO_PAGAMENTO: "Aguardando pagamento",
  PAGO: "Pago",
  EM_SEPARACAO: "Em separação",
  EM_TRANSPORTE: "Em transporte",
  ENTREGUE: "Entregue",
  CANCELADO: "Cancelado",
};

export const AdminDashboardPage = () => {
  const { authenticatedUser } = useAuth();
  const authorities = authenticatedUser?.authorities?.map((item) => item.authority) ?? [];
  const allowed = authorities.some((role) => ["ROLE_ADMIN", "ROLE_OPERADOR", "ROLE_VISUALIZADOR"].includes(role));
  const [dashboard, setDashboard] = useState<DashboardData | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!allowed) return;
    api.get<DashboardData>("/admin/dashboard")
      .then((response) => setDashboard(response.data))
      .catch(() => setError("Não foi possível carregar o dashboard."));
  }, [allowed]);

  if (!allowed) return <Navigate to="/" replace />;
  const maxSales = Math.max(1, ...(dashboard?.monthlySales.map((item) => item.total) ?? [1]));
  const money = (value: number) => value.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });

  return (
    <div className="p-4">
      <h1>Dashboard administrativo</h1>
      {error && <p className="p-error">{error}</p>}
      {!dashboard && !error && <p>Carregando indicadores...</p>}
      {dashboard && (
        <div className="flex flex-column gap-4">
          <Card title="Total de pedidos"><div className="text-4xl font-bold">{dashboard.totalOrders}</div></Card>
          <div className="grid">
            {Object.entries(labels).map(([status, label]) => (
              <div className="col-12 md:col-4" key={status}>
                <Card title={label}>
                  <div className="text-3xl font-bold">{dashboard.ordersByStatus[status as OrderStatus] ?? 0}</div>
                </Card>
              </div>
            ))}
          </div>
          <Card title="Valor vendido — últimos 12 meses">
            <div className="flex flex-column gap-3">
              {dashboard.monthlySales.map((item) => (
                <div key={item.month}>
                  <div className="flex justify-content-between mb-1">
                    <span>{item.month}</span><strong>{money(item.total)}</strong>
                  </div>
                  <ProgressBar value={(item.total / maxSales) * 100} showValue={false} />
                </div>
              ))}
            </div>
          </Card>
        </div>
      )}
    </div>
  );
};
