import { useCallback, useEffect, useRef, useState } from "react";
import { Navigate } from "react-router-dom";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { Dialog } from "primereact/dialog";
import { Dropdown } from "primereact/dropdown";
import { InputText } from "primereact/inputtext";
import { Tag } from "primereact/tag";
import { Toast } from "primereact/toast";
import { api } from "@/lib/axios";
import { useAuth } from "@/context/hooks/use-auth";

type OrderStatus = "AGUARDANDO_PAGAMENTO" | "PAGO" | "EM_SEPARACAO" | "EM_TRANSPORTE" | "ENTREGUE" | "CANCELADO";
type AttachmentType = "NOTA_FISCAL" | "COMPROVANTE" | "OUTRO";

interface OrderSummary {
  id: number;
  date: string;
  totalValue: number;
  status: OrderStatus;
  customerName: string;
  customerUsername: string;
  customerEmail?: string;
  trackingCode?: string;
}

interface Attachment {
  id: number;
  type: AttachmentType;
  originalFilename: string;
  contentType: string;
  sizeBytes: number;
}

interface OrderDetail extends OrderSummary {
  items: { productId: number; productName?: string; quantity: number; price: number }[];
  attachments: Attachment[];
  history: { previousStatus?: OrderStatus; newStatus: OrderStatus; changedBy: string; changedAt: string }[];
}

interface PageResponse<T> {
  content: T[];
  totalElements: number;
}

const statuses = [
  { label: "Aguardando pagamento", value: "AGUARDANDO_PAGAMENTO" },
  { label: "Pago", value: "PAGO" },
  { label: "Em separação", value: "EM_SEPARACAO" },
  { label: "Em transporte", value: "EM_TRANSPORTE" },
  { label: "Entregue", value: "ENTREGUE" },
  { label: "Cancelado", value: "CANCELADO" },
];

const attachmentTypes = [
  { label: "Nota fiscal (PDF)", value: "NOTA_FISCAL" },
  { label: "Comprovante", value: "COMPROVANTE" },
  { label: "Outro", value: "OUTRO" },
];

const statusLabel = (status: OrderStatus) =>
  statuses.find((item) => item.value === status)?.label ?? status;

export const AdminOrdersPage = () => {
  const { authenticatedUser } = useAuth();
  const authorities = authenticatedUser?.authorities?.map((item) => item.authority) ?? [];
  const canView = authorities.some((role) => ["ROLE_ADMIN", "ROLE_OPERADOR", "ROLE_VISUALIZADOR"].includes(role));
  const canOperate = authorities.some((role) => ["ROLE_ADMIN", "ROLE_OPERADOR"].includes(role));
  const [orders, setOrders] = useState<OrderSummary[]>([]);
  const [totalRecords, setTotalRecords] = useState(0);
  const [loading, setLoading] = useState(false);
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState(20);
  const [statusFilter, setStatusFilter] = useState<OrderStatus | null>(null);
  const [customerFilter, setCustomerFilter] = useState("");
  const [fromDate, setFromDate] = useState("");
  const [toDate, setToDate] = useState("");
  const [selectedOrder, setSelectedOrder] = useState<OrderDetail | null>(null);
  const [dialogVisible, setDialogVisible] = useState(false);
  const [newStatus, setNewStatus] = useState<OrderStatus | null>(null);
  const [trackingCode, setTrackingCode] = useState("");
  const [attachmentType, setAttachmentType] = useState<AttachmentType>("OUTRO");
  const [file, setFile] = useState<File | null>(null);
  const [saving, setSaving] = useState(false);
  const toast = useRef<Toast>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const loadOrders = useCallback(async () => {
    setLoading(true);
    try {
      const response = await api.get<PageResponse<OrderSummary>>("/admin/orders", {
        params: {
          page,
          size: rows,
          sort: "date,desc",
          status: statusFilter ?? undefined,
          customer: customerFilter.trim() || undefined,
          fromDate: fromDate ? `${fromDate}T00:00:00` : undefined,
          toDate: toDate ? `${toDate}T23:59:59` : undefined,
        },
      });
      setOrders(response.data.content);
      setTotalRecords(response.data.totalElements);
    } catch {
      toast.current?.show({ severity: "error", summary: "Erro", detail: "Não foi possível carregar os pedidos.", life: 3500 });
    } finally {
      setLoading(false);
    }
  }, [page, rows, statusFilter, customerFilter, fromDate, toDate]);

  useEffect(() => {
    if (canView) void loadOrders();
  }, [canView, loadOrders]);

  const openOrder = async (id: number) => {
    try {
      const response = await api.get<OrderDetail>(`/admin/orders/${id}`);
      setSelectedOrder(response.data);
      setNewStatus(response.data.status);
      setTrackingCode(response.data.trackingCode ?? "");
      setDialogVisible(true);
    } catch {
      toast.current?.show({ severity: "error", summary: "Erro", detail: "Não foi possível abrir o pedido.", life: 3500 });
    }
  };

  const refreshDetail = async () => {
    if (!selectedOrder) return;
    const response = await api.get<OrderDetail>(`/admin/orders/${selectedOrder.id}`);
    setSelectedOrder(response.data);
  };

  const updateStatus = async () => {
    if (!selectedOrder || !newStatus) return;
    setSaving(true);
    try {
      const response = await api.patch<OrderDetail>(`/admin/orders/${selectedOrder.id}/status`, {
        status: newStatus,
        trackingCode,
      });
      setSelectedOrder(response.data);
      await loadOrders();
      toast.current?.show({ severity: "success", summary: "Sucesso", detail: "Status do pedido atualizado.", life: 3000 });
    } catch (error: any) {
      toast.current?.show({
        severity: "error",
        summary: "Não foi possível alterar o status",
        detail: error.response?.data?.message ?? "Verifique as regras de transição e os anexos obrigatórios.",
        life: 5000,
      });
    } finally {
      setSaving(false);
    }
  };

  const uploadAttachment = async () => {
    if (!selectedOrder || !file) return;
    const formData = new FormData();
    formData.append("file", file);
    formData.append("type", attachmentType);
    setSaving(true);
    try {
      await api.post(`/admin/orders/${selectedOrder.id}/attachments`, formData, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setFile(null);
      if (fileInputRef.current) fileInputRef.current.value = "";
      await refreshDetail();
      toast.current?.show({ severity: "success", summary: "Sucesso", detail: "Anexo enviado.", life: 3000 });
    } catch (error: any) {
      toast.current?.show({ severity: "error", summary: "Erro no anexo", detail: error.response?.data?.message ?? "Não foi possível enviar o arquivo.", life: 4500 });
    } finally {
      setSaving(false);
    }
  };

  const downloadAttachment = async (attachment: Attachment) => {
    if (!selectedOrder) return;
    try {
      const response = await api.get(`/admin/orders/${selectedOrder.id}/attachments/${attachment.id}`, { responseType: "blob" });
      const url = URL.createObjectURL(response.data);
      const link = document.createElement("a");
      link.href = url;
      link.download = attachment.originalFilename;
      link.click();
      URL.revokeObjectURL(url);
    } catch {
      toast.current?.show({ severity: "error", summary: "Erro", detail: "Não foi possível baixar o anexo.", life: 3000 });
    }
  };

  if (!canView) return <Navigate to="/" replace />;

  const brl = (value: number) => value.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });

  return (
    <div className="p-4 pt-6">
      <Toast ref={toast} />
      <Card title="Pedidos">
        <div className="flex flex-wrap gap-2 mb-4 align-items-end">
          <div className="flex flex-column gap-2">
            <label htmlFor="order-status-filter">Status</label>
            <Dropdown id="order-status-filter" value={statusFilter} options={statuses} onChange={(event) => { setPage(0); setStatusFilter(event.value ?? null); }} placeholder="Todos" showClear className="w-14rem" />
          </div>
          <div className="flex flex-column gap-2">
            <label htmlFor="order-customer-filter">Cliente</label>
            <InputText id="order-customer-filter" value={customerFilter} onChange={(event) => setCustomerFilter(event.target.value)} placeholder="Nome, usuário ou e-mail" />
          </div>
          <div className="flex flex-column gap-2">
            <label htmlFor="order-from-date">De</label>
            <InputText id="order-from-date" type="date" value={fromDate} onChange={(event) => setFromDate(event.target.value)} />
          </div>
          <div className="flex flex-column gap-2">
            <label htmlFor="order-to-date">Até</label>
            <InputText id="order-to-date" type="date" value={toDate} onChange={(event) => setToDate(event.target.value)} />
          </div>
          <Button label="Buscar" icon="pi pi-search" onClick={() => { setPage(0); void loadOrders(); }} />
        </div>
        <DataTable value={orders} dataKey="id" lazy paginator first={page * rows} rows={rows} totalRecords={totalRecords}
          onPage={(event) => { setPage(event.page ?? 0); setRows(event.rows); }} loading={loading}
          emptyMessage="Nenhum pedido encontrado." responsiveLayout="scroll">
          <Column field="id" header="Pedido" />
          <Column field="date" header="Data" body={(item: OrderSummary) => new Date(item.date).toLocaleString("pt-BR")} />
          <Column field="customerName" header="Cliente" />
          <Column field="totalValue" header="Valor" body={(item: OrderSummary) => brl(item.totalValue)} />
          <Column field="status" header="Status" body={(item: OrderSummary) => <Tag value={statusLabel(item.status)} severity={item.status === "CANCELADO" ? "danger" : item.status === "ENTREGUE" ? "success" : "info"} />} />
          <Column header="Detalhes" body={(item: OrderSummary) => <Button label="Abrir" icon="pi pi-eye" size="small" onClick={() => void openOrder(item.id)} />} />
        </DataTable>
      </Card>

      <Dialog header={selectedOrder ? `Pedido #${selectedOrder.id}` : "Pedido"} visible={dialogVisible}
        onHide={() => setDialogVisible(false)} style={{ width: "min(900px, 95vw)" }} maximizable>
        {selectedOrder && (
          <div className="flex flex-column gap-4">
            <div className="grid">
              <div className="col-12 md:col-6"><strong>Cliente:</strong> {selectedOrder.customerName} ({selectedOrder.customerUsername})</div>
              <div className="col-12 md:col-6"><strong>E-mail:</strong> {selectedOrder.customerEmail || "Não informado"}</div>
              <div className="col-12 md:col-6"><strong>Data:</strong> {new Date(selectedOrder.date).toLocaleString("pt-BR")}</div>
              <div className="col-12 md:col-6"><strong>Total:</strong> {brl(selectedOrder.totalValue)}</div>
            </div>
            <div>
              <h3>Itens</h3>
              {selectedOrder.items.map((item, index) => <div key={index}>{item.productName ?? `Produto #${item.productId}`} — {item.quantity} × {brl(item.price)}</div>)}
            </div>
            <div>
              <h3>Anexos</h3>
              {selectedOrder.attachments.map((attachment) => (
                <div key={attachment.id} className="flex align-items-center gap-2 mb-2">
                  <span>{attachment.originalFilename} ({attachment.type})</span>
                  <Button label="Baixar" icon="pi pi-download" size="small" text onClick={() => void downloadAttachment(attachment)} />
                </div>
              ))}
              {selectedOrder.attachments.length === 0 && <p>Nenhum anexo enviado.</p>}
            </div>
            {canOperate && (
              <div className="border-top-1 surface-border pt-3">
                <h3>Atualizar pedido</h3>
                <div className="flex flex-wrap gap-2 align-items-end">
                  <div className="flex flex-column gap-2">
                    <label>Status</label>
                    <Dropdown value={newStatus} options={statuses} onChange={(event) => setNewStatus(event.value)} className="w-16rem" />
                  </div>
                  <div className="flex flex-column gap-2">
                    <label>Código de rastreio</label>
                    <InputText value={trackingCode} onChange={(event) => setTrackingCode(event.target.value)} />
                  </div>
                  <Button label="Salvar status" icon="pi pi-check" loading={saving} onClick={() => void updateStatus()} />
                </div>
                <h3 className="mt-4">Adicionar anexo</h3>
                <div className="flex flex-wrap gap-2 align-items-end">
                  <div className="flex flex-column gap-2">
                    <label>Tipo</label>
                    <Dropdown value={attachmentType} options={attachmentTypes} onChange={(event) => setAttachmentType(event.value)} className="w-14rem" />
                  </div>
                  <div className="flex flex-column gap-2">
                    <label>Arquivo (máximo 10 MB)</label>
                    <input
                      ref={fileInputRef}
                      type="file"
                      accept="application/pdf,image/png,image/jpeg"
                      className="hidden"
                      onChange={(event) => setFile(event.target.files?.[0] ?? null)}
                    />
                    <Button
                      type="button"
                      label="Escolher arquivo"
                      icon="pi pi-folder-open"
                      outlined
                      onClick={() => fileInputRef.current?.click()}
                    />
                    <small className="text-color-secondary">
                      {file ? `Arquivo selecionado: ${file.name}` : "Nenhum arquivo selecionado"}
                    </small>
                  </div>
                  <Button label="Enviar anexo" icon="pi pi-upload" disabled={!file} loading={saving} onClick={() => void uploadAttachment()} />
                </div>
              </div>
            )}
            <div>
              <h3>Histórico de status</h3>
              {selectedOrder.history.map((entry, index) => (
                <div key={index} className="mb-2">
                  {entry.previousStatus ? statusLabel(entry.previousStatus) : "Criação"} → {statusLabel(entry.newStatus)}
                  <small className="block text-color-secondary">{new Date(entry.changedAt).toLocaleString("pt-BR")} · {entry.changedBy}</small>
                </div>
              ))}
            </div>
          </div>
        )}
      </Dialog>
    </div>
  );
};
